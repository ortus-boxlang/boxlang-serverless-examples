# BoxLang Serverless Examples

One orders API, written once in BoxLang, running unchanged on AWS Lambda, Azure Functions and Google Cloud Functions.

```
orders/    the shared app: handlers, models, validation, database, AI summary, and the contract test suite
aws/       AWS Lambda project (also has EventBridge and S3 triggers)
azure/     Azure Functions project
google/    Google Cloud Functions project
scripts/   install-modules.sh, fake-ollama.py
```

Each cloud project copies `orders/src/main/bx` into its own `src/main/bx` at build time (Gradle task `syncOrders`) and runs the same JUnit contract (`orders/src/test/java/.../OrdersApiContract.java`). A cloud only supplies `send( request )`.

## The API

| Method | Path | Result |
|---|---|---|
| GET | `/health` | public, `{ "status": "ok" }` |
| GET | `/orders?status=&limit=&offset=` | paged list |
| POST | `/orders` | 201, validated |
| GET, PUT, DELETE | `/orders/{id}` | 200, 200, 204 |
| GET | `/orders/{id}/summary` | AI summary through bx-ai |

Everything except `/health` needs the `x-api-key` header (env `API_KEY`, default `dev-key`). Errors share one envelope: `{ "error": "...", "message": "..." }`, and validation adds `fields`.

AWS only: an EventBridge schedule event builds a nightly totals report, and an S3 upload event processes new objects. Azure and Google runtimes are HTTP only.

## Run the tests

Needs JDK 21. No cloud account, no Docker.

```bash
scripts/install-modules.sh aws      # bx-derby and bx-ai from ForgeBox
cd aws && ./gradlew test
```

Repeat with `azure` and `google`. Expected: 23 tests on AWS (21 contract plus 2 trigger tests), 21 on Azure and on Google.

## Run it over HTTP (Google invoker)

```bash
scripts/install-modules.sh google
cd google && ./gradlew runFunction -PtestPort=9099
curl -H 'x-api-key: dev-key' localhost:9099/orders
```

## Configuration (environment)

| Variable | Default | Purpose |
|---|---|---|
| `API_KEY` | `dev-key` | the x-api-key value |
| `DB_DRIVER`, `DB_URL`, `DB_USER`, `DB_PASSWORD` | in-memory Derby | any JDBC database |
| `AI_PROVIDER` | `mock` | `mock`, `ollama`, `openai`, `claude`, ... |
| `AI_MODEL`, `OLLAMA_URL`, `AI_API_KEY` | | provider settings |
| `DEBUG_ERRORS` | off | adds a `debug` field to 500 responses |

Use the in-memory database for tests only. Point `DB_URL` at a real database for deployments.

## AI summary with a tiny local model

```bash
ollama pull qwen3:0.6b
AI_PROVIDER=ollama AI_MODEL=qwen3:0.6b ./gradlew test
```

`scripts/fake-ollama.py` is a stand-in that answers `/api/chat` with a canned reply. It exercises the Ollama code path without a model. It is not a model.

## Known limits

- The starter templates still pin older runtimes. These projects use AWS 1.20.0, Google 1.20.0 and Azure 1.2.0.
- Nothing here has been deployed to a real cloud account by the author of this repo's tests. The tests drive each runtime's own runner.
