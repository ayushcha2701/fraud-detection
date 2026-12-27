import pandas as pd
from pathlib import Path
from features import add_hour, distance_km, add_night

data_path = Path("../data/fraudTrain.csv")
cols= ["is_fraud", "amt", "long", "lat", "merch_lat", "merch_long", "trans_date_trans_time"]
cutoff = pd.Timestamp("2020-04-01")


def add_features(table: pd.DataFrame) -> pd.DataFrame:
    table = add_hour(table)
    table = distance_km(table)
    table = add_night(table)
    return table

def load_data() -> tuple[pd.DataFrame, pd.DataFrame]:
    
    data_read = pd.read_csv(data_path, usecols=cols)
    dates = pd.to_datetime(data_read["trans_date_trans_time"])
    train = data_read[dates< cutoff]
    validate = data_read[dates>=cutoff]

    return add_features(train), add_features(validate)


if __name__ == "__main__":
    train, validate = load_data()

    print("Train's shape", train.shape)
    print("Validate's shape", validate.shape)
    print("Number of Fraud: ", train["is_fraud"].sum())
    fraud_percentage = len(train[train["is_fraud"]==1])/len(train)*100
    print(f"In Train's data whats the fraud percentage: {fraud_percentage:.2f}%")
    validate_percentage = len(validate[validate["is_fraud"] == 1])/ len(validate)*100
    print(f"In Validation's data whats the fraud percentage: {validate_percentage:.2f}%")
   



