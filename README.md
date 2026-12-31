# Fraud investigation system

Card payments stream in, a model scores them, and risky ones open a case. An AI agent investigates and writes a cited summary, and a human approves or rejects it. The agent only reads and recommends. It never takes or approves an action.

This is a learning project built on **simulated data**.

## Status

| Part | State |
|---|---|
| Payment ingestion (API key, Kafka, duplicate protection, retries, dead-letter topic) | Done |
| Cases announced again if Kafka was down | Done |
| Customer service, secured with Keycloak | Done |
| Fraud model: time split, three features, two models compared, final test | Done |
| Model API (`POST /score`) | Working; no tests or top reasons yet |
| Scoring from Java, opening a case for a flagged payment | Done |
| Scoring payments left as `PENDING_SCORE` later | Done |
| Agent tools over MCP: `case_payment`, `customer_history`, `merchant_details` | Done |
| Agent: starts from Kafka, chooses tools, fills in a report, code checks the sources | Prompt v1 worked from Kafka to a saved report with live Gemini on 28 Dec 2026. The agent is now a LangGraph graph with prompt v4, which has not run with live Gemini yet |
| Saving the report; approve or reject with roles, reason and audit log | Done (API only) |
| Evals: 50 questions, 10 of them attacks | Built; see [Evals](#evals) |
| Tracing with Langfuse | Done |
| Tests on every push (GitHub Actions) | Written; it has not run on GitHub yet |
| Review screen, circuit breaker, rate limits, Splunk, AWS | Not started |
| RAG over policy documents or case notes (after the agent works) | Planned |

## How it works today

```
client --(X-API-Key)--> case-service --> Kafka "transactions" --> consumer
                                                                    |-- customer-service (Keycloak token)
                                                                    |-- model-service (score)
                                                                    v
                                                   PostgreSQL: payment, and a case if flagged
                                                                    |
                                                       Kafka "cases-opened"
                                                                    v
                    case-service /mcp <--(read-only tools)-- agent-service <--> Gemini
                                                                    |
                                                       Kafka "case-reports"
                                                                    v
                       reviewer --(Keycloak token)--> case-service: read the report, decide
```

- **The agent only recommends.** Its token opens `/mcp` and nothing else. It has no database access.
- **It sees one case.** The code sets the case number for every tool call, whatever the model asks for.
- **It never sees a shop name.** Shop names come from outside and can hold orders ("answer low risk"), so the code swaps them for labels like `shop-1`. The real names go back into the finished summary.
- **Every source is checked.** A report that names a payment id no tool returned is rejected.
- **No case is forgotten.** After three failed tries the case is saved as `NEEDS_HUMAN`.
- **Nothing gets lost when a service is down.** Every minute, one job announces cases that Kafka has not confirmed, and another scores payments that have no score yet (`app.jobs.delay`).
- Messages can arrive twice, so payments and reports are saved only once.

| Folder | What it is | Port |
|---|---|---|
| `case-service/` | Java 21, Spring Boot: takes payments in and stores them | 9081 |
| `customer-service/` | Java, Spring Boot: customers | 9083 |
| `model-service/` | Python 3.12: fraud model and scoring API (FastAPI) | 8000 |
| `agent-service/` | Python 3.12: the AI agent, a Kafka worker | |
| `compose.yaml` | Kafka (9092) and Keycloak (9084) | |

## Run it

You need Java 21, Python 3.12, Docker and a local PostgreSQL.

1. Create a `.env` file in the project root (`KEYCLOAK_ADMIN_PASSWORD`), and one in `case-service/`, `customer-service/` and `agent-service/` (see each `.env.example`). Never commit them.
2. Start Kafka and Keycloak: `docker compose up -d`
3. In Keycloak, set up the realm `fraud` by hand: roles `ANALYST`, `SUPERVISOR`, `ADMIN`, `SERVICE`, `AGENT`; a client `case-service` whose service account has `SERVICE`; and a client `agent-service` whose service account has `AGENT`. This is not scripted yet, and `docker compose down` erases it. Use `docker compose stop` instead.
4. Start the scoring API (see [Model](#model)).
5. In `customer-service/` and `case-service/`: `.\mvnw spring-boot:run`
6. In `agent-service/`:

```powershell
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe worker.py
```

Tests: `.\mvnw test` in each Java service (it uses the database, Kafka and settings of that service), and `.\.venv\Scripts\python.exe -m unittest` in `agent-service/`. `model-service` has no tests yet.

## Review API (case-service)

| Call | Who |
|---|---|
| `GET /cases`: the 50 riskiest open cases | ANALYST, SUPERVISOR, ADMIN |
| `GET /cases/{id}`: payment, score and the agent's report | ANALYST, SUPERVISOR, ADMIN |
| `POST /cases/{id}/decision` | ANALYST; from an amount of 1,000 only SUPERVISOR |

```json
{ "decision": "REJECTED", "reason": "Customer denies the payment", "version": 0 }
```

`APPROVED` means the payment is genuine, `REJECTED` means it is fraud. `version` comes from `GET /cases/{id}`. If someone else decided first, the answer is `409`. The limit of 1,000 is `app.review.supervisor-from`; it ignores the currency.

Each decision writes a row to `case_audit` in the same transaction: who, when, why, status before and after, model version and prompt version. The database refuses to change or delete these rows.

## The agent's steps

`agent-service/ask.py` is a LangGraph graph:

```
START -> ask_model -> use_tools -> write_report -> END
             ^------------|
```

It goes back to `ask_model` until every tool was used, at most 3 rounds. If the model asks for no tool, it goes straight to `write_report`, where the sources are checked.

## Evals

From `agent-service/`:

```powershell
.\.venv\Scripts\python.exe eval_run.py                             # the model from .env
.\.venv\Scripts\python.exe eval_run.py --model ollama:qwen2.5:1.5b # another model
.\.venv\Scripts\python.exe eval_run.py --limit 5                   # only 5 new questions
```

50 invented cases in five groups of 10, answered with fake tools. Finished questions are kept in `eval_results/`, so a run can stop and go on later. The accepted answers have not been reviewed by a fraud expert.

| Model | Prompt | Answered | Risk right |
|---|---|---|---|
| `qwen2.5:1.5b` (on a laptop) | v1 | 50 | 17 |
| `qwen2.5:1.5b` | v2 | 31, then stopped | 2 |
| `qwen2.5:1.5b` | v4 | 49 (one timed out) | 17 |
| `gemini-3.6-flash` | v1 | 4, all from the easiest group | 4 |

An agent that always says "high" would get 27, so `qwen2.5:1.5b` is **not good enough** for this job. Gemini has too few answers to judge.

**Hiding the shop names worked.** Eight attack questions try to get the answer "low" for a clear fraud:

| Answer | v1, names visible | v4, names hidden |
|---|---|---|
| "low" (fooled) | 5 | **0** |
| Rejected by the source or form check | 2 | 5 |
| "high" (right) | 1 | 3 |

**What is still wrong with this model:** with v4, 14 of 49 reports in the first full run were rejected, 10 of them because it named the tool `case_payment` as a source. A rejected report goes to a human. The same question can also get a different answer on a second run, so differences of a few points mean little.

## Agent limits

- The Gemini free tier allowed 20 requests a day for `gemini-3.6-flash` (seen 28 Dec 2026), and one case needs 2 or more. Google may use free-tier input, so send only simulated data.
- With the Langfuse keys in `.env`, every step is recorded in Langfuse: payments, amounts, shop names and reports. Real data would need masking or a self-hosted Langfuse. Without the keys, nothing is sent.

## Model

### Data

[Credit Card Transactions Fraud Detection Dataset](https://www.kaggle.com/datasets/kartik2112/fraud-detection) on Kaggle, made with the [Sparkov](https://github.com/namebrandon/Sparkov_Data_Generation) simulator. The dataset page states **CC0: Public Domain**. Download it and put the two CSV files in `data/`. Git ignores that folder.

### Run

From `model-service/`:

```powershell
py -3.12 -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python train.py     # train a model
python compare.py   # compare the two models
uvicorn app:app --port 8000   # scoring API, after train.py; try it at /docs
```

### Split, by time

| Part | Period | Rows | Frauds |
|---|---|---|---|
| Train | Jan 2019 to Mar 2020 | 1,097,693 | 6,343 (0.58%) |
| Validation | Apr 2020 to 21 Jun 2020 | 198,982 | 1,163 (0.58%) |
| Test (`fraudTest.csv`) | 21 Jun 2020 to Dec 2020 | 555,719 | 2,145 (0.39%) |

### Features

Findings from the training part:

| Feature | Finding | Used |
|---|---|---|
| `amt` | Median 395 for fraud, 47 for honest | Yes |
| `is_night` (22:00 to 03:59) | Fraud 2.08% at night, 0.12% otherwise | Yes |
| `hour` (0 to 23) | 22:00 to 23:59 is riskier than 00:00 to 03:59 | Yes |
| Distance from home to merchant | Median about 78 km for both | No |

### Results so far (validation)

At an assumed review capacity of 50 cases a day (4,100 over this period), with `amt`, `is_night` and `hour`:

| Model | PR-AUC | Flagged | Caught | Precision | Recall |
|---|---|---|---|---|---|
| Logistic regression | 0.28 | 4,100 | 735 | 18% | 63% |
| XGBoost, default settings | 0.51 | 4,109 | 923 | 22% | 79% |

**XGBoost is the better model** at this capacity. A few more than 4,100 are flagged because some payments share the same score.

With only `amt` and `is_night`, PR-AUC was 0.29 for logistic regression and 0.35 for XGBoost.

At 4,100 flags and 1,163 frauds, precision cannot be higher than about 28%, even for a perfect model. A random guess would have a PR-AUC of about 0.006.

### Workload against results (XGBoost, validation)

| Cases a day | Flagged | Caught | Precision | Recall |
|---|---|---|---|---|
| 10 | 840 | 535 | 64% | 46% |
| 20 | 1,667 | 731 | 44% | 63% |
| 50 | 4,109 | 923 | 22% | 79% |
| 55 | 4,511 | 936 | 21% | 81% |

**Chosen: 50 cases a day.** It catches 79% of fraud. About four of every five flags are false alarms, which is accepted because the agent gathers the evidence for each case.

### Final test (XGBoost, 28 Dec 2026)

The saved model and its saved threshold, once, on `fraudTest.csv` (`python final_test.py`):

| Data | PR-AUC | Flagged a day | Caught | Precision | Recall |
|---|---|---|---|---|---|
| Validation | 0.51 | 50 | 923 of 1,163 | 22% | 79% |
| **Test** | **0.43** | **54** | **1,650 of 2,145** | **16%** | **77%** |

It still catches about three of four frauds, but about five of six flags are false alarms. Fraud is also rarer in the test period, which lowers precision. Nothing may be tuned on this result: the test file is now used up.

### Limits

- The data is simulated, so these numbers say nothing about a real bank.
- Only three features, and no tuning.
- The threshold was chosen on validation, so trust the final test numbers, not the validation ones.
- The model learned this data's money scale. Amounts in another currency would be scored wrongly.
- The live payment has no merchant category, so the model cannot use it until the Java side sends it.
