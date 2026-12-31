"""The one final test of the saved model, on data that was never used before.

    python final_test.py --rehearse   on the validation data, to check this script
    python final_test.py              on fraudTest.csv. Run it once, and change nothing after it.

It uses the saved model and the saved threshold, exactly like app.py does.
"""
import argparse
import json
import sys
from pathlib import Path

import pandas as pd
from sklearn.metrics import average_precision_score
from xgboost import XGBClassifier

from features import add_hour, add_night
from split import cutoff

RESULT = Path("final_test_result.json")
COLUMNS = ["is_fraud", "amt", "trans_date_trans_time"]


def measure(table, model, info):
    table = add_night(add_hour(table))
    scores = model.predict_proba(table[info["features"]])[:, 1]
    is_fraud = table["is_fraud"] == 1
    flagged = scores >= info["threshold"]
    caught = int((flagged & is_fraud).sum())
    when = pd.to_datetime(table["trans_date_trans_time"])
    days = (when.max() - when.min()).days + 1
    return {
        "model_version": info["model_version"],
        "threshold": info["threshold"],
        "from": str(when.min().date()),
        "to": str(when.max().date()),
        "payments": len(table),
        "frauds": int(is_fraud.sum()),
        "flagged": int(flagged.sum()),
        "flagged_per_day": round(float(flagged.sum() / days), 1),
        "caught": caught,
        "precision": round(float(caught / flagged.sum()), 3),
        "recall": round(float(caught / is_fraud.sum()), 3),
        "pr_auc": round(float(average_precision_score(is_fraud, scores)), 3),
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--rehearse", action="store_true")
    rehearse = parser.parse_args().rehearse
    if RESULT.exists() and not rehearse:
        sys.exit(f"The final test was already done. See {RESULT}.")

    info = json.loads(Path("model_info.json").read_text())
    model = XGBClassifier()
    model.load_model("model.json")

    if rehearse:
        table = pd.read_csv("../data/fraudTrain.csv", usecols=COLUMNS)
        table = table[pd.to_datetime(table["trans_date_trans_time"]) >= cutoff]
    else:
        table = pd.read_csv("../data/fraudTest.csv", usecols=COLUMNS)

    result = json.dumps(measure(table, model, info), indent=2)
    if not rehearse:
        RESULT.write_text(result + "\n")
    print(result)
