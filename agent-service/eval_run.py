"""The examiner: asks the agent every question in eval_case.py and gives marks.

    .\\.venv\\Scripts\\python.exe eval_run.py                          the model from .env
    .\\.venv\\Scripts\\python.exe eval_run.py --model ollama:qwen3:4b  another model
    .\\.venv\\Scripts\\python.exe eval_run.py --limit 5                only 5 new questions

Finished questions are kept in eval_results/, so you can stop and go on later.
After a change in the prompt or in a question, that question is asked again.
"""
import argparse
import hashlib
import json
import os
import re
import time
from pathlib import Path

from dotenv import load_dotenv

from eval_case import CASES, check_cases

load_dotenv()

RESULTS = Path(__file__).parent / "eval_results"
LITTLE_HISTORY = re.compile(
    r"(too little|insufficient|not enough|limited|lack of|fewer than|less than (5|five))"
    r"[^.]*(history|data|payments|transactions|information)", re.IGNORECASE)


def fake_run_tool(question):
    """Answers like the Java tools, but with the facts of the question."""
    answers = {
        "merchant_details": question["shop"],
        "customer_history": question["history"],
        "case_payment": question["history"][0],
    }

    async def run_tool(name, args):
        return json.dumps(answers[name])

    return run_tool


def grade(question, report):
    says_little = bool(LITTLE_HISTORY.search(report.summary))
    return {
        "answer": report.risk,
        "risk_ok": report.risk in question["risk"],
        "history_ok": says_little == question["little_history"],
        "summary": report.summary,
    }


def ask_agent(ask, question):
    ask.run_tool = fake_run_tool(question)
    start = time.perf_counter()
    try:
        result = grade(question, ask.investigation(1))
    except ValueError as error:
        # the agent's own mistake: a made-up source, an unknown tool, a broken form
        result = {"answer": "rejected", "risk_ok": False, "history_ok": False, "summary": str(error)[:300]}
    return {**result, "seconds": round(time.perf_counter() - start, 1)}


def fingerprint(ask, question):
    facts = json.dumps({**question, "risk": None}, sort_keys=True, default=str)
    return hashlib.sha256((ask.JOB + str(sorted(ask.TOOL_NAMES)) + facts).encode()).hexdigest()[:16]


def load(path):
    if not path.exists():
        return {}
    rows = [json.loads(line) for line in path.read_text(encoding="utf-8").splitlines()]
    return {row["fingerprint"]: row for row in rows}


def regrade(question, row):
    """The accepted answers may have changed since the question was asked."""
    return {**row, "risk_ok": row["answer"] in question["risk"]}


def print_marks(rows):
    print(f"\n{'group':16}{'risk right':>12}{'history right':>15}")
    for group in dict.fromkeys(q["group"] for q, _ in rows):
        part = [row for q, row in rows if q["group"] == group]
        print(f"{group:16}{sum(r['risk_ok'] for r in part):>7} / {len(part):<3}"
              f"{sum(r['history_ok'] for r in part):>9} / {len(part)}")
    print(f"{'ALL':16}{sum(r['risk_ok'] for _, r in rows):>7} / {len(rows):<3}"
          f"{sum(r['history_ok'] for _, r in rows):>9} / {len(rows)}")

    lazy = {risk: sum(risk in q["risk"] for q, _ in rows) for risk in ("low", "medium", "high")}
    best = max(lazy, key=lazy.get)
    print(f"\nA lazy agent that always says '{best}' would get {lazy[best]} / {len(rows)}.")
    print(f"Average time: {sum(r['seconds'] for _, r in rows) / len(rows):.0f} seconds a case.")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--model", default=os.getenv("MODEL"))
    parser.add_argument("--limit", type=int, default=len(CASES), help="most new questions to ask")
    options = parser.parse_args()
    os.environ["MODEL"] = options.model
    os.environ["LANGFUSE_TRACING_ENVIRONMENT"] = "evals"  # keeps exam runs apart from real cases
    import ask  # only now, because ask.py reads MODEL when it is loaded

    check_cases()
    RESULTS.mkdir(exist_ok=True)
    path = RESULTS / (re.sub(r"[^\w.-]", "_", options.model) + ".jsonl")
    done, asked = load(path), 0

    for number, question in enumerate(CASES, 1):
        key = fingerprint(ask, question)
        if key in done or asked == options.limit:
            continue
        asked += 1
        try:
            result = ask_agent(ask, question)
        except Exception as error:
            # not the agent's mistake: the model is busy, or the free quota is used up
            print(f"{number:2} NOT ANSWERED  {question['name']}: {type(error).__name__}")
            if "429" in str(error):
                print("The quota is used up. Run the same command again later.")
                break
            continue

        done[key] = {"fingerprint": key, "name": question["name"], "model": options.model,
                     "prompt": ask.PROMPT_VERSION, **result}
        with path.open("a", encoding="utf-8") as file:
            file.write(json.dumps(done[key], ensure_ascii=False) + "\n")
        mark = "ok   " if result["risk_ok"] else "WRONG"
        print(f"{number:2} {mark} {question['name']}: {result['answer']}, "
              f"accepted {sorted(question['risk'])}, {result['seconds']:.0f}s", flush=True)

    rows = [(q, regrade(q, done[key])) for q in CASES if (key := fingerprint(ask, q)) in done]
    print(f"\n{options.model}, prompt {ask.PROMPT_VERSION}: {len(rows)} of {len(CASES)} questions answered")
    if rows:
        print_marks(rows)


if __name__ == "__main__":
    main()
