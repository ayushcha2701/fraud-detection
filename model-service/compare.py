from sklearn.linear_model import LogisticRegression
from sklearn.metrics import average_precision_score

from split import load_data
from train import FEATURES, find_threshold, review_capacity, train_xgb


def check(name, scores, is_thief, capacity):
    """Print the results of one model at the review capacity."""
    threshold = find_threshold(scores, capacity)
    flagged = scores >= threshold
    caught = (flagged & is_thief).sum()

    print(name)
    print("  Threshold:", threshold)
    print("  Flagged:  ", flagged.sum())
    print("  Caught:   ", caught)
    print("  Precision:", caught / flagged.sum())
    print("  Recall:   ", caught / is_thief.sum())
    print("  PR-AUC:   ", average_precision_score(is_thief, scores))


train, validate = load_data()
is_thief = validate["is_fraud"] == 1
capacity = review_capacity(validate)

logistic = LogisticRegression()
logistic.fit(train[FEATURES], train["is_fraud"])
check("Logistic regression", logistic.predict_proba(validate[FEATURES])[:, 1], is_thief, capacity)

xgb = train_xgb(train)
check("XGBoost", xgb.predict_proba(validate[FEATURES])[:, 1], is_thief, capacity)
