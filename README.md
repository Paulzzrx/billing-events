# billing-events

[![CI](https://github.com/Paulzzrx/billing-events/actions/workflows/ci.yml/badge.svg)](https://github.com/Paulzzrx/billing-events/actions/workflows/ci.yml)

A small fintech-style system with **two services that talk through AWS SQS**:

- **billing-api** (Kotlin + Spring Boot) creates charges, marks them as paid, uploads a receipt to **S3** and publishes a `ChargePaid` event to **SQS**.
- **notification-worker** (Java + Spring Boot) reads the queue, saves a notification and "sends" an e-mail (it only writes a log line).

Everything runs **locally and for free** on [LocalStack](https://www.localstack.cloud/), an AWS emulator. The infrastructure (bucket, queue, dead-letter queue) is created with **Terraform**. You don't need an AWS account.

## Architecture

```mermaid
flowchart LR
    client([curl / Swagger UI]) -->|POST /charges/:id/pay| api[billing-api<br/>Kotlin + Spring Boot<br/>H2]
    api -->|PutObject receipt| s3[(S3 bucket<br/>billing-receipts)]
    api -->|SendMessage ChargePaid| sqs[[SQS queue<br/>charge-paid]]
    sqs -->|ReceiveMessage long polling| worker[notification-worker<br/>Java + Spring Boot<br/>H2]
    sqs -.->|after 3 failed receives| dlq[[SQS DLQ<br/>charge-paid-dlq]]
    worker -->|GET /notifications| client2([curl])
    subgraph LocalStack [LocalStack - AWS emulator on localhost:4566]
        s3
        sqs
        dlq
    end
```

1. `POST /charges/{id}/pay` changes the charge from `PENDING` to `PAID`.
2. billing-api uploads a text receipt to S3 (`receipts/charge-{id}.txt`).
3. billing-api sends a `ChargePaid` JSON message to the `charge-paid` queue.
4. notification-worker receives the message, saves a `Notification`, logs `Sending e-mail to ...` and **deletes** the message.
5. If processing fails, the message is **not** deleted. SQS delivers it again, and after 3 receives it moves the message to the **DLQ**.

## Tech stack

| Area | Tools |
|---|---|
| Languages | Kotlin 1.9 (billing-api), Java 21 (notification-worker) |
| Framework | Spring Boot 3.5 (Web, Validation, Data JPA, Scheduling), springdoc OpenAPI |
| Database | H2 in-memory (one per service) |
| AWS | S3 and SQS with the AWS SDK for Java v2, emulated by LocalStack |
| Infrastructure as code | Terraform (AWS provider) |
| Build / tests | Gradle multi-project (Kotlin DSL), JUnit 5, MockMvc, AssertJ, Testcontainers |
| Delivery | Docker multi-stage images, Docker Compose, GitHub Actions |

### Why LocalStack?

Real AWS can cost money and needs an account and keys. LocalStack runs S3 and SQS inside a
Docker container on `localhost:4566`, so the exact same SDK and Terraform code can be tested
at **zero cost**. The only difference from real AWS is the endpoint URL and the credentials:
LocalStack accepts the documented default credentials `test` / `test` (they are **not** secrets).

> The compose file pins `localstack/localstack:4.14.0`, the last free Community image.
> Newer LocalStack images require a (free for non-commercial use) auth token.

## How to run

### Option 1: everything with Docker Compose

```bash
docker compose up --build
```

This starts LocalStack, runs `infra/terraform` once in a short-lived `terraform` container
(creates the bucket, queue and DLQ), then starts both services:

- billing-api: http://localhost:8081 (Swagger UI: http://localhost:8081/swagger-ui.html)
- notification-worker: http://localhost:8082/notifications

### Option 2: services with Gradle + LocalStack

```bash
docker compose up -d localstack          # only the AWS emulator
cd infra/terraform && terraform init && terraform apply -auto-approve && cd ../..
./gradlew :services:billing-api:bootRun
./gradlew :services:notification-worker:bootRun   # in another terminal
```

### Option 3: billing-api alone, no Docker at all (`local` profile)

```bash
./gradlew :services:billing-api:bootRun --args='--spring.profiles.active=local'
```

The `local` profile replaces S3 and SQS with in-memory fakes (`InMemoryReceiptStorage`,
`InMemoryEventPublisher`). Receipts and events are only logged, so you can try the API
and its business rules without LocalStack. The worker has nothing to read in this mode.

## Endpoints

### billing-api (port 8081)

| Method | Path | Description |
|---|---|---|
| POST | `/charges` | Create a charge (starts as `PENDING`) |
| GET | `/charges` | List charges |
| GET | `/charges/{id}` | Get one charge |
| POST | `/charges/{id}/pay` | Mark as paid (idempotent), upload receipt, publish `ChargePaid` |
| POST | `/charges/{id}/cancel` | Cancel a `PENDING` charge |

### notification-worker (port 8082)

| Method | Path | Description |
|---|---|---|
| GET | `/notifications` | Notifications processed from the queue (newest first) |

### Example flow

```bash
# 1. Create a charge
curl -X POST http://localhost:8081/charges \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Maria Silva","customerEmail":"maria@example.com","document":"12345678901","amount":150.00,"dueDate":"2030-01-10"}'

# 2. Pay it (run it twice: same response, only one event is published)
curl -X POST http://localhost:8081/charges/1/pay

# 3. See the notification created by the worker
curl http://localhost:8082/notifications

# Optional: look inside LocalStack with the AWS CLI
aws --endpoint-url=http://localhost:4566 s3 ls s3://billing-receipts/receipts/
aws --endpoint-url=http://localhost:4566 sqs get-queue-attributes \
  --queue-url http://localhost:4566/000000000000/charge-paid-dlq --attribute-names ApproximateNumberOfMessages
```

Errors use the RFC 7807 "problem detail" format, for example:

```json
{"title":"Conflict","status":409,"detail":"Charge 1 is already paid and cannot be canceled"}
```

## Business rules

- A new charge is `PENDING`. Allowed transitions: `PENDING -> PAID` and `PENDING -> CANCELED`.
- `document` must be a CPF (11 digits) or CNPJ (14 digits), numbers only.
- `amount` must be greater than zero (2 decimal places, `BigDecimal`, never `double` for money).
- `dueDate` cannot be in the past.
- **Paying is idempotent**: paying a `PAID` charge returns the same charge, with the same `paidAt`, and does not upload or publish anything again.
- Paying a `CANCELED` charge returns `409 Conflict`. Canceling a `PAID` charge returns `409 Conflict`. Canceling twice is allowed (same result).
- **The worker is idempotent too**: SQS delivers messages "at least once", so the worker skips any `eventId` it already processed (the column is also `unique`).
- A message that cannot be processed is left in the queue; after 3 receives SQS sends it to the DLQ.

## Project structure

```
billing-events/
├── services/
│   ├── billing-api/                       # Kotlin
│   │   ├── src/main/kotlin/com/paulzzrx/billing/
│   │   │   ├── charge/                    # Charge entity, DTOs, service (rules), controller
│   │   │   ├── receipt/                   # ReceiptStorage + S3 / in-memory implementations
│   │   │   ├── messaging/                 # ChargePaidEvent, EventPublisher + SQS / in-memory
│   │   │   ├── config/                    # AwsConfig (real clients), LocalFakesConfig ("local")
│   │   │   └── error/                     # GlobalExceptionHandler (@RestControllerAdvice)
│   │   ├── src/test/kotlin/...            # service, MockMvc and LocalStack tests
│   │   └── Dockerfile
│   └── notification-worker/               # Java
│       ├── src/main/java/com/paulzzrx/notifications/
│       │   ├── worker/                    # ChargePaidPoller (SQS loop), ChargePaidHandler
│       │   ├── notification/              # Notification entity, repository, controller
│       │   └── config/                    # SqsClient configuration
│       ├── src/test/java/...              # handler, poller (fake SqsClient), controller
│       └── Dockerfile
├── infra/terraform/                       # S3 bucket, SQS queue + DLQ (see its README)
├── docker-compose.yml                     # localstack + terraform + both services
├── .github/workflows/ci.yml
├── build.gradle.kts / settings.gradle.kts # Gradle multi-project build
└── gradlew                                # Gradle wrapper (no local Gradle install needed)
```

## Tests

```bash
./gradlew test                                   # 27 tests, no Docker needed
./gradlew :services:billing-api:integrationTest  # LocalStack via Testcontainers (needs Docker)
```

| Module | Test class | What it checks |
|---|---|---|
| billing-api | `ChargeServiceTest` (9) | State transitions, idempotent payment publishes once, receipt stored, not found |
| billing-api | `ChargeControllerTest` (8) | HTTP status codes, validation errors, 404/409, pay twice via HTTP |
| billing-api | `LocalStackIntegrationTest` (2, tag `integration`) | Real S3 upload and SQS send against LocalStack |
| notification-worker | `ChargePaidHandlerTest` (5) | JSON parsing, duplicate `eventId` ignored, invalid messages rejected |
| notification-worker | `ChargePaidPollerTest` (4) | Delete on success, keep on failure, one bad message doesn't block others |
| notification-worker | `NotificationControllerTest` (1) | `GET /notifications` |

The AWS calls are behind two small interfaces (`ReceiptStorage`, `EventPublisher`), so unit
tests use in-memory fakes. The worker tests use a hand-written `FakeSqsClient`.
The integration test is tagged `integration`: the default `test` task skips it, and CI runs it
in a separate job (GitHub runners have Docker).

CI (`.github/workflows/ci.yml`) has three jobs: build + unit tests, LocalStack integration
tests, and `terraform fmt -check` + `terraform validate`.

## What I learned

- Writing a Spring Boot API in **Kotlin** (data classes, null safety, `val`/`var`) next to a **Java** service in the same Gradle build.
- How **asynchronous messaging** decouples services: billing-api doesn't know or wait for the worker.
- **At-least-once delivery**: why both the payment endpoint and the consumer must be **idempotent**.
- **Dead-letter queues** and redrive policies for messages that keep failing.
- Using the **AWS SDK v2** for S3 and SQS, and pointing it to LocalStack with an endpoint override.
- Creating infrastructure with **Terraform** and switching between LocalStack and real AWS with variables.
- Keeping cloud code testable by putting it behind small interfaces.

## Next steps

- Deploy to real AWS: container images on **ECR** + **ECS Fargate**, or the worker as a **Lambda** triggered by SQS.
- Replace H2 with **PostgreSQL** (RDS) and add Flyway migrations.
- **Transactional outbox** so the database update and the SQS message can never get out of sync.
- Real e-mails with **SES**, and pre-signed S3 URLs to download receipts.
- Remote Terraform state (S3 backend) and separate `dev`/`prod` environments.

## License

[MIT](LICENSE) © 2026 Paulo Santos
