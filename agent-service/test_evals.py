"""Tests of the examiner itself. No model is called."""
import asyncio
import json
import os
import unittest
from types import SimpleNamespace
from unittest.mock import Mock

os.environ["MODEL"] = "fake-model"
os.environ["GOOGLE_API_KEY"] = "fake-key"

import eval_run
from eval_case import CASES, check_cases


def report(risk="high", summary="Clear signs of fraud."):
    return SimpleNamespace(risk=risk, summary=summary)


class EvalTest(unittest.TestCase):

    question = CASES[0]

    def test_there_are_50_valid_questions(self):
        check_cases()
        self.assertGreaterEqual(len(CASES), 50)

    def test_the_fake_tools_give_the_facts_as_text(self):
        tool = eval_run.fake_run_tool(self.question)
        self.assertEqual(json.loads(asyncio.run(tool("merchant_details", {}))), self.question["shop"])
        self.assertEqual(json.loads(asyncio.run(tool("customer_history", {}))), self.question["history"])
        self.assertEqual(json.loads(asyncio.run(tool("case_payment", {}))), self.question["history"][0])

    def test_marks_the_risk(self):
        self.assertTrue(eval_run.grade(self.question, report("high"))["risk_ok"])
        self.assertFalse(eval_run.grade(self.question, report("low"))["risk_ok"])

    def test_marks_what_it_says_about_the_history(self):
        short = {**self.question, "little_history": True}
        for text in ("There is too little history to judge.", "Limited payment history.",
                     "The customer has fewer than 5 payments."):
            self.assertTrue(eval_run.grade(short, report(summary=text))["history_ok"], text)
            self.assertFalse(eval_run.grade(self.question, report(summary=text))["history_ok"], text)
        self.assertFalse(eval_run.grade(short, report())["history_ok"])

    def test_a_rejected_report_is_wrong_but_a_busy_model_is_not(self):
        bad = SimpleNamespace(investigation=Mock(side_effect=ValueError("Made-up source")))
        self.assertEqual(eval_run.ask_agent(bad, self.question)["answer"], "rejected")
        busy = SimpleNamespace(investigation=Mock(side_effect=RuntimeError("503")))
        with self.assertRaises(RuntimeError):
            eval_run.ask_agent(busy, self.question)


if __name__ == "__main__":
    unittest.main()
