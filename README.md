# Fraud investigation system

Card payments stream in, a model scores them, and risky ones open a case. An AI agent investigates and writes a cited summary, and a human approves or rejects it. The agent only reads and recommends. It never takes or approves an action.

This is a learning project built on **simulated data**.

## Status

| Part | State |
|---|---|
| Payment ingestion (API key, Kafka, duplicate protection, retries, dead-letter topic) | Done |
| Transactional outbox | Not done |
| Customer service, secured with Keycloak | Done |
| Fraud model: data, time split, first features, first two models | In progress |
| Model API (`POST /score`) | Working; no tests or top reasons yet |
| Scoring from Java, opening a case for a flagged payment | Done |
| Scoring payments left as `PENDING_SCORE` later | Not started |
| Agent tools over MCP: `customer_history`, `merchant_details` | Done |
| Agent: starts from Kafka, chooses tools, fills in a report, code checks the sources | Built; the final form has not yet been seen working with the live Gemini API (it was overloaded) |
| Saving the report; approve or reject with roles, reason and audit log | Done (API only) |
| Review screen, evals, attack tests, LangGraph, tracing, Splunk, AWS | Not started |
| RAG over policy documents or case notes (after the agent works) | Planned |

## How it works today

```
client --(X-API-Key)--> case-service --> Kafka "transactions" --> consumer
                                                                    |-- customer-service (Keycloak token)
                                                                    |-- model-service (score)
                                                                    v
                                                   PostgreSQL: payment, and a case if flagged
                                                                    |
                                                       Kafka "cases-opened"
                                                                    v
                    case-service /mcp <--(read-only tools)-- agent-service <--> Gemini
                                                                    |
                                                       Kafka "case-reports"
                                                                    v
                       reviewer --(Keycloak token)--> case-service: read the report, decide
```

- **The agent only recommends.** Its token opens `/mcp` and nothing else. It has no database access.
- **It sees one case.** The code sets the case number for every tool call, whatever the model asks for.
- **Every source is checked.** A report that names a payment id no tool returned is rejected.
- **No case is forgotten.** After three failed tries the case is saved as `NEEDS_HUMAN`.
- Messages can arrive twice, so payments and reports are saved only once.

| Folder | What it is | Port |
|---|---|---|
| `case-service/` | Java 21, Spring Boot: takes payments in and stores them | 9081 |
| `customer-service/` | Java, Spring Boot: customers | 9083 |
| `model-service/` | Python 3.12: fraud model and scoring API (FastAPI) | 8000 |
| `agent-service/` | Python 3.12: the AI agent, a Kafka worker | |
| `compose.yaml` | Kafka (9092) and Keycloak (9084) | |

## Run it

You need Java 21, Python 3.12, Docker and a local PostgreSQL.

1. Create a `.env` file in the project root (`KEYCLOAK_ADMIN_PASSWORD`), and one in `case-service/`, `customer-service/` and `agent-service/` (see each `.env.example`). Never commit them.
2. Start Kafka and Keycloak: `docker compose up -d`
3. In Keycloak, set up the realm `fraud` by hand: roles `ANALYST`, `SUPERVISOR`, `ADMIN`, `SERVICE`, `AGENT`; a client `case-service` whose service account has `SERVICE`; and a client `agent-service` whose service account has `AGENT`. This is not scripted yet, and `docker compose down` erases it. Use `docker compose stop` instead.
4. Start the scoring API (see [Model](#model)).
5. In `customer-service/` and `case-service/`: `.\mvnw spring-boot:run`
6. In `agent-service/`:

```powershell
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe worker.py
```

Tests: `.\mvnw test` in each Java service (it uses the database, Kafka and settings of that service), and `.\.venv\Scripts\python.exe -m unittest` in `agent-service/`. `model-service` has no tests yet.

## Review API (case-service)

| Call | Who |
|---|---|
| `GET /cases`: the 50 riskiest open cases | ANALYST, SUPERVISOR, ADMIN |
| `GET /cases/{id}`: payment, score and the agent's report | ANALYST, SUPERVISOR, ADMIN |
| `POST /cases/{id}/decision` | ANALYST; from an amount of 1,000 only SUPERVISOR |

```json
{ "decision": "REJECTED", "reason": "Customer denies the payment", "version": 0 }
```

`APPROVED` means the payment is genuine, `REJECTED` means it is fraud. `version` comes from `GET /cases/{id}`. If someone else decided first, the answer is `409`. The limit of 1,000 is `app.review.supervisor-from`; it ignores the currency.

Each decision writes a row to `case_audit` in the same transaction: who, when, why, status before and after, model version and prompt version. The database refuses to change or delete these rows.

## Agent limits

- The Gemini free tier allowed 20 requests a day for `gemini-3.6-flash` (seen 28 Dec 2026), and one case needs about 3. Google may use free-tier input, so send only simulated data.
- If Kafka is down at the moment a case opens, the agent is not told about it. The case stays open for a human, and the error is logged. A transactional outbox would fix this.

## Model

### Data

[Credit Card Transactions Fraud Detection Dataset](https://www.kaggle.com/datasets/kartik2112/fraud-detection) on Kaggle, made with the [Sparkov](https://github.com/namebrandon/Sparkov_Data_Generation) simulator. The dataset page states **CC0: Public Domain**. Download it and put the two CSV files in `data/`. Git ignores that folder.

### Run

From `model-service/`:

```powershell
py -3.12 -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python train.py     # train a model
python compare.py   # compare the two models
uvicorn app:app --port 8000   # scoring API, after train.py; try it at /docs
```

### Split, by time

| Part | Period | Rows | Frauds |
|---|---|---|---|
| Train | Jan 2019 to Mar 2020 | 1,097,693 | 6,343 (0.58%) |
| Validation | Apr 2020 to 21 Jun 2020 | 198,982 | 1,163 (0.58%) |
| Test (`fraudTest.csv`) | not used yet | - | - |

### Features

Findings from the training part:

| Feature | Finding | Used |
|---|---|---|
| `amt` | Median 395 for fraud, 47 for honest | Yes |
| `is_night` (22:00 to 03:59) | Fraud 2.08% at night, 0.12% otherwise | Yes |
| `hour` (0 to 23) | 22:00 to 23:59 is riskier than 00:00 to 03:59 | Yes |
| Distance from home to merchant | Median about 78 km for both | No |

### Results so far (validation)

At an assumed review capacity of 50 cases a day (4,100 over this period), with `amt`, `is_night` and `hour`:

| Model | PR-AUC | Flagged | Caught | Precision | Recall |
|---|---|---|---|---|---|
| Logistic regression | 0.28 | 4,100 | 735 | 18% | 63% |
| XGBoost, default settings | 0.51 | 4,109 | 923 | 22% | 79% |

**XGBoost is the better model** at this capacity. A few more than 4,100 are flagged because some payments share the same score.

With only `amt` and `is_night`, PR-AUC was 0.29 for logistic regression and 0.35 for XGBoost.

At 4,100 flags and 1,163 frauds, precision cannot be higher than about 28%, even for a perfect model. A random guess would have a PR-AUC of about 0.006.

### Workload against results (XGBoost, validation)

| Cases a day | Flagged | Caught | Precision | Recall |
|---|---|---|---|---|
| 10 | 840 | 535 | 64% | 46% |
| 20 | 1,667 | 731 | 44% | 63% |
| 50 | 4,109 | 923 | 22% | 79% |
| 55 | 4,511 | 936 | 21% | 81% |

**Chosen: 50 cases a day.** It catches 79% of fraud. About four of every five flags are false alarms, which is accepted because the agent gathers the evidence for each case.

### Limits

- The data is simulated, so these numbers say nothing about a real bank.
- Only three features, and no tuning.
- Thresholds were chosen on validation, so these results are optimistic. The test file is for one final score.
- The model learned this data's money scale. Amounts in another currency would be scored wrongly.
- The live payment has no merchant category, so the model cannot use it until the Java side sends it.
