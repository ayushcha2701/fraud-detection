import pandas as pd
from pathlib import Path
from features import add_hour, distance_km, add_night

data_path = Path("../data/fraudTrain.csv")
cols= ["is_fraud", "amt", "long", "lat", "merch_lat", "merch_long", "trans_date_trans_time"]
data_read = pd.read_csv(data_path, usecols= cols)
dates = pd.to_datetime(data_read["trans_date_trans_time"])
cutoff = pd.Timestamp("2020-04-01")
train = data_read[dates < cutoff].copy()
validation = data_read[dates >= cutoff].copy()

train = add_hour(train)
train = distance_km(train)
validation = add_hour(validation)
validation = distance_km(validation)
train = add_night(train)
validation = add_night(validation)

print(train.shape)
print(validation.shape)

print("Fraud: ", train["is_fraud"].sum())
print("Fraud percentage: ", train["is_fraud"].mean()*100)
print("Fraud train: ", (train["is_fraud"].sum()/ len(train)) )
print("Fraud validation: ", (validation["is_fraud"].sum()/ len(validation)) )
print("train first date", train["trans_date_trans_time"].min())
print("train last date", train["trans_date_trans_time"].max())
print("validation first date", validation["trans_date_trans_time"].min())
print("validation last date", validation["trans_date_trans_time"].max())
print(train.groupby("hour")["is_fraud"].mean() * 100)
print("is fraud :", train[train["is_fraud"] == 1]["amt"].median())
print("is not fraud:", train[train["is_fraud"] == 0]["amt"].median())

print("Not fraud distance: " ,train[train["is_fraud"]==0]["distance_km"].median())
print("fraud distance: " ,train[train["is_fraud"]==1]["distance_km"].median())
print(train[["hour", "is_night"]].head())
print(train.groupby("is_night")["is_fraud"].mean() * 100)


