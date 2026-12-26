import os
from pathlib import Path
import pandas as pd

data_path = Path("..")/"data"/"fraudTrain.csv"
df = pd.read_csv(data_path)

rows, cols = df.shape
print("Rows: ", rows)
print("Columns: ", cols)

print("Is any value missing?: ", df.isna().sum())
print("How many are fraud, and what percent?: ", df["is_fraud"].value_counts(), df["is_fraud"].mean())
dates = pd.to_datetime(df["trans_date_trans_time"])
print("What are the first and last dates?: ", dates.min(), dates.max())

