"""Tests without Google, Kafka or Java: all three are replaced by fakes.

Run: .\\.venv\\Scripts\\python.exe -m unittest
"""
import json
import logging
import os
import unittest
from unittest.mock import Mock, patch

os.environ["MODEL"] = "fake-model"
os.environ["GOOGLE_API_KEY"] = "fake-key"

from langchain_core.messages import AIMessage

import ask
import worker


def wants(*names):
    calls = [{"name": n, "args": {"caseId": 999}, "id": str(i)} for i, n in enumerate(names)]
    return AIMessage(content="", tool_calls=calls)


def report(*sources):
    return ask.Report(summary="s", risk="high", sources=list(sources))


class InvestigationTest(unittest.TestCase):

    def investigate(self, replies, final):
        self.tool_calls = []

        async def fake_tool(name, args):
            self.tool_calls.append((name, args))
            return '[{"transactionId": "txn-1"}]' if name == "customer_history" else "{}"

        self.chat = Mock(invoke=Mock(side_effect=replies))
        with patch.object(ask, "run_tool", fake_tool), \
                patch.object(ask, "model_with_tool", self.chat), \
                patch.object(ask, "report_model", Mock(invoke=Mock(return_value=final))):
            return ask.investigation(7)

    def test_returns_a_report_with_real_sources(self):
        result = self.investigate([wants("customer_history"), AIMessage(content="done")], report("txn-1"))
        self.assertEqual(result.sources, ["txn-1"])

    def test_the_model_cannot_look_at_another_case(self):
        self.investigate([wants("customer_history"), AIMessage(content="done")], report("txn-1"))
        self.assertEqual(self.tool_calls, [("customer_history", {"caseId": 7})])

    def test_rejects_a_made_up_source(self):
        with self.assertRaisesRegex(ValueError, "Made-up source"):
            self.investigate([wants("customer_history"), AIMessage(content="done")], report("txn-1", "txn-55"))

    def test_rejects_a_report_without_sources(self):
        with self.assertRaisesRegex(ValueError, "no sources"):
            self.investigate([AIMessage(content="done")], report())

    def test_rejects_an_unknown_tool(self):
        with self.assertRaisesRegex(ValueError, "Unknown tool"):
            self.investigate([wants("approve_case")], report("txn-1"))
        self.assertEqual(self.tool_calls, [])

    def test_stops_asking_when_every_tool_was_used(self):
        self.investigate([wants(*ask.TOOL_NAMES)] * 10, report("txn-1"))
        self.assertEqual(self.chat.invoke.call_count, 1)

    def test_stops_after_the_maximum_number_of_rounds(self):
        self.investigate([wants("customer_history")] * 10, report("txn-1"))
        self.assertEqual(self.chat.invoke.call_count, ask.MAX_ROUNDS)


class WorkerTest(unittest.TestCase):

    def setUp(self):
        logging.disable(logging.CRITICAL)
        self.addCleanup(logging.disable, logging.NOTSET)

    def build(self, *outcomes):
        with patch.object(worker, "investigation", side_effect=outcomes), patch.object(worker.time, "sleep"):
            return worker.build_result(7)

    def test_tries_again_after_a_failure(self):
        self.assertEqual(self.build(RuntimeError("busy"), report("txn-1"))["status"], "COMPLETED")

    def test_gives_the_case_to_a_human_when_every_try_fails(self):
        result = self.build(*[RuntimeError("busy")] * worker.MAX_TRIES)
        self.assertEqual((result["caseId"], result["status"]), (7, "NEEDS_HUMAN"))

    def test_a_refused_report_is_an_error(self):
        producer = Mock()
        producer.flush.return_value = 1
        with self.assertRaises(RuntimeError):
            worker.send(producer, {"caseId": 7})

    def test_a_broken_message_has_no_case_id(self):
        for value in (b"junk", b"{}", b"[]", b'{"caseId": null}', None):
            self.assertIsNone(worker.read_case_id(Mock(value=Mock(return_value=value))))
        good = Mock(value=Mock(return_value=json.dumps({"caseId": 7}).encode()))
        self.assertEqual(worker.read_case_id(good), 7)

    def test_commits_only_after_the_report_was_sent(self):
        message = Mock(error=Mock(return_value=None), value=Mock(return_value=b'{"caseId": 7}'))
        consumer = Mock(poll=Mock(side_effect=[message, KeyboardInterrupt]))
        with patch.object(worker, "Consumer", return_value=consumer), patch.object(worker, "Producer"), \
                patch.object(worker, "build_result", return_value={"status": "COMPLETED", "risk": "low"}), \
                patch.object(worker, "send", side_effect=RuntimeError):
            with self.assertRaises(RuntimeError):
                worker.main()
        consumer.commit.assert_not_called()


if __name__ == "__main__":
    unittest.main()
