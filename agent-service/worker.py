import json
import logging
import os
import time

from confluent_kafka import Consumer, Producer
from dotenv import load_dotenv

from ask import PROMPT_VERSION, investigation

load_dotenv()

KAFKA = os.getenv("KAFKA_SERVERS", "127.0.0.1:9092")
CASES_TOPIC = "cases-opened"
REPORTS_TOPIC = "case-reports"
MAX_TRIES = 3

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
log = logging.getLogger("worker")


def build_result(case_id):
    result = {
        "caseId": case_id,
        "model": os.environ["MODEL"],
        "promptVersion": PROMPT_VERSION,
    }
    for attempt in range(1, MAX_TRIES + 1):
        try:
            report = investigation(case_id)
            return {**result, "status": "COMPLETED", **report.model_dump()}
        except Exception:
            log.exception("Case %s failed, try %s of %s", case_id, attempt, MAX_TRIES)
            if attempt < MAX_TRIES:
                time.sleep(30 * attempt)
    return {**result, "status": "NEEDS_HUMAN", "summary": None, "risk": None, "sources": []}


def send(producer, result):
    errors = []

    def on_delivery(error, _message):
        if error:
            errors.append(error)

    producer.produce(
        REPORTS_TOPIC,
        key=str(result["caseId"]),
        value=json.dumps(result),
        on_delivery=on_delivery,
    )
    if producer.flush(10) > 0 or errors:
        raise RuntimeError("Kafka did not accept the report")


def read_case_id(message):
    try:
        return int(json.loads(message.value())["caseId"])
    except (KeyError, TypeError, ValueError):
        return None


def main():
    consumer = Consumer({
        "bootstrap.servers": KAFKA,
        "group.id": "fraud-agent",
        "auto.offset.reset": "earliest",
        "enable.auto.commit": False,
        "max.poll.interval.ms": 1800000,
    })
    producer = Producer({"bootstrap.servers": KAFKA, "enable.idempotence": True})
    consumer.subscribe([CASES_TOPIC])
    log.info("Waiting for cases")

    try:
        while True:
            message = consumer.poll(1.0)
            if message is None:
                continue
            if message.error():
                log.warning("Kafka: %s", message.error())
                continue

            case_id = read_case_id(message)
            if case_id is None:
                log.error("Skipping a message without a valid caseId")
            else:
                log.info("Investigating case %s", case_id)
                result = build_result(case_id)
                send(producer, result)
                log.info("Case %s: %s, risk %s", case_id, result["status"], result["risk"])

            consumer.commit(message, asynchronous=False)
    except KeyboardInterrupt:
        log.info("Stopping")
    finally:
        consumer.close()


if __name__ == "__main__":
    main()