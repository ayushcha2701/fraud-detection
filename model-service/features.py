import pandas as pd
import numpy as np

def add_hour(table):
    table = table.copy()
    table["hour"] = pd.to_datetime(table["trans_date_trans_time"]).dt.hour
    return table 

def distance_km(table):
    table = table.copy()
    merch_lat, merch_lon = np.radians(table["merch_lat"]), np.radians(table["merch_long"])
    home_lat, home_lon = np.radians(table["lat"]), np.radians(table["long"])

    distance = (
        np.sin((merch_lat - home_lat) / 2) ** 2
        + np.cos(home_lat) * np.cos(merch_lat) * np.sin((merch_lon - home_lon) / 2) ** 2
    )

    table["distance_km"] = 2*6371*np.arcsin(np.sqrt(distance))

    return table

def add_night(table):
    table = table.copy()
    table["is_night"] = ((table["hour"] >= 22) | (table["hour"] < 4)).astype(int)
    return table
