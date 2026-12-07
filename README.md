# Incident Triage

A small three-service application used as the starting point of the lecture
**"CI/CD/CT Pipeline"** (course *DevOps and Cloud Application Basics*).

A user describes an incident, the system predicts its category
(`DATABASE`, `NETWORK`, `SECURITY`, `DEPLOYMENT`, `STORAGE`).

This repository is the **skeleton only**: the application code. Everything that builds, tests,
trains and ships it automatically is written during the lecture.

## Services

| Service | Stack | Port | What it does |
|---|---|---|---|
| `frontend` | React 19, TypeScript, SCSS, axios, Vite | 5173 (dev) | Form and list of incidents, shows the model version |
| `backend` | Java 25, Spring Boot 4.1 (Web MVC) | 8081 | REST API for incidents, asks `ai-service` for the category |
| `ai-service` | Java 25, Spring Boot 4.1, Spring AI 2.0 | 8082 | Classifier on local ONNX sentence embeddings |

Each service follows the same layering: **model** (records / types), **view** (JSON over REST, or
React components), **controller** (Spring controllers, or React hooks), plus services and repositories.

```
frontend ──/api──▶ backend ──/api/classify──▶ ai-service ──▶ model/ (vector-store.json, metrics.json)
```

## The model

`ai-service` does not call any external AI API. It embeds text locally with the
`all-MiniLM-L6-v2` sentence-transformer and classifies by k-nearest neighbours over an index of
labelled examples.

* Training data: `ai-service/data/train.csv`, hold-out data: `ai-service/data/test.csv`.
* `train` mode builds the index, evaluates it on the hold-out set and writes two files into the
  model directory (`TRIAGE_MODEL_DIR`, default `ai-service/model`):
  `vector-store.json` (the index) and `metrics.json` (accuracy and sizes).
* Without a trained model the service starts, but answers `503` and reports `DOWN` in
  `/actuator/health`.
* On first use the ONNX model and its tokenizer (about 90 MB) are downloaded and cached under
  `~/.cache/incident-triage/onnx`; DJL caches its native libraries under `~/.djl.ai`.
  Later starts work offline.

## Prerequisites

* JDK 25 (Maven is downloaded by the wrapper)
* Node.js 22
* Internet access on the first run (Maven and npm dependencies, the ONNX model and tokenizer,
  DJL native libraries); later runs work offline

## Run locally

Three terminals, from the repository root.

**1. ai-service** — train once, then serve:

```bash
cd ai-service
./mvnw -q package -DskipTests
java -jar target/ai-service.jar train     # writes model/vector-store.json and model/metrics.json
java -jar target/ai-service.jar           # http://localhost:8082
```

**2. backend**

```bash
cd backend
./mvnw spring-boot:run                    # http://localhost:8081
```

**3. frontend**

```bash
cd frontend
npm install
npm run dev                               # http://localhost:5173
```

Open http://localhost:5173, submit an incident such as
*"Replication lag on the orders database keeps growing"* and watch it get a category.

## Try the API

```bash
curl -s -X POST localhost:8082/api/classify -H 'Content-Type: application/json' \
     -d '{"text":"Users cannot resolve the internal DNS name of the payment gateway"}'

curl -s -X POST localhost:8081/api/incidents -H 'Content-Type: application/json' \
     -d '{"title":"Disk full","description":"The backup volume on the file server has no free space left"}'

curl -s localhost:8081/api/incidents
curl -s localhost:8081/api/model
curl -s localhost:8082/actuator/health
```

## Tests

```bash
(cd backend    && ./mvnw verify)    # unit and MockMvc tests, JaCoCo report in target/site/jacoco
(cd ai-service && ./mvnw verify)    # tests use a fake embedding model: no download, no network
(cd frontend   && npm run typecheck && npm run build)
```

## Configuration

| Variable | Service | Default | Meaning |
|---|---|---|---|
| `TRIAGE_AI_BASE_URL` | backend | `http://localhost:8082` | Where `ai-service` lives |
| `TRIAGE_MODEL_DIR` | ai-service | `model` | Where the model is read from / written to |
| `TRIAGE_MODEL_VERSION` | ai-service | `local` | Label stored in `metrics.json` by `train` |
| `TRIAGE_DATA_TRAIN`, `TRIAGE_DATA_TEST` | ai-service | `data/train.csv`, `data/test.csv` | Datasets |
| `TRIAGE_KNN_K` | ai-service | `5` | Neighbours that vote for a category |
| `SPRING_AI_EMBEDDING_TRANSFORMER_CACHE_DIRECTORY` | ai-service | `~/.cache/incident-triage/onnx` | Where the ONNX model and tokenizer are cached |
| `BACKEND_URL` | frontend (dev server) | `http://localhost:8081` | Proxy target for `/api` |
