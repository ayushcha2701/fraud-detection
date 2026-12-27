from fastapi import FastAPI
import json
from xgboost import XGBClassifier
from pydantic import BaseModel
import pandas as pd
from features import add_hour, distance_km, add_night


app = FastAPI()


@app.get("/health")
def health():
    return {"status": "ok", "model_version": info["model_version"]}



with open("model_info.json") as file:
    info = json.load(file)

model = XGBClassifier()
model.load_model("model.json")


class Payment(BaseModel):
    amt: float
    trans_date_trans_time: str


@app.post("/score")
def score(payment : Payment):

    table = pd.DataFrame([{"amt": payment.amt, "trans_date_trans_time": payment.trans_date_trans_time }])
    table = add_hour(table)
    table = add_night(table)
    features = info["features"]
    score = float(model.predict_proba(table[features])[:,1][0])
    threshold = info["threshold"]
    return{
        "score" : score,
        "flagged": score >= threshold,
        "model_version" : info["model_version"]
    }