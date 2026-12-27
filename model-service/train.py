import json

import numpy as np
import pandas as pd
from xgboost import XGBClassifier

from split import load_data

MODEL_VERSION = "xgb-1"
FEATURES = ["amt", "is_night", "hour"]
CASES_PER_DAY = 50  # assumption: what reviewers can handle


def train_xgb(table):
    """Learn from a table and give back the trained model."""
    model = XGBClassifier()
    model.fit(table[FEATURES], table["is_fraud"])
    return model


def review_capacity(table):
    """How many cases the reviewers can check over the period in this table."""
    when = pd.to_datetime(table["trans_date_trans_time"])
    days = (when.max() - when.min()).days + 1
    return CASES_PER_DAY * days


def find_threshold(scores, capacity):
    """The score of the last payment that still fits in the capacity."""
    return float(np.sort(scores)[-capacity])


if __name__ == "__main__":
    train, validate = load_data()

    model = train_xgb(train)
    scores = model.predict_proba(validate[FEATURES])[:, 1]
    threshold = find_threshold(scores, review_capacity(validate))

    model.save_model("model.json")

    info = {"model_version": MODEL_VERSION, "features": FEATURES, "threshold": threshold}
    with open("model_info.json", "w") as file:
        json.dump(info, file, indent=2)

    print("Saved model.json and model_info.json")
    print(info)
