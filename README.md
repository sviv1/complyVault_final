# ComplyVault – Multi-Tenant Communications Compliance Platform

ComplyVault ingests enterprise communications (Email and Slack), normalizes them into a canonical
schema, evaluates them against compliance policies, flags violations for review, and makes the
archive searchable — with every lifecycle step recorded in an audit trail.

## Architecture

```
Ingestion ──▶ Kafka ──▶ Normalizer & Retention ──▶ Kafka ──┬──▶ Policy Engine ──▶ PostgreSQL (violations)
                                                           │          └──▶ AWS SNS (violation alerts)
                                                           └──▶ Search ──▶ Elasticsearch
            All services ──▶ Audit Service (central audit trail)
            Angular UI ──▶ Policy Engine & Search REST APIs
```

## Services

| Service | Folder | Port | Responsibility |
|---|---|---|---|
| Ingestion & Validation | `ingestion-service` | 8080 | Accepts Email/Slack JSON, validates against JSON schemas, deduplicates, publishes to Kafka |
| Normalizer & Retention | `normalizer-retention-service` | 8086 | Converts messages to a canonical schema, stores raw copies, applies per-tenant retention policies |
| Policy Engine | `policy-engine` | 8084 | Evaluates regex compliance policies, stores violations, tenant-scoped review APIs, SNS alerts |
| Search | `search-service` | 8083 | Keyword and full-text search over normalized messages with Elasticsearch |
| Audit | `audit-service` | 8085 | Central audit-event service with pluggable storage (file / MongoDB) |
| Web UI | `complyvault-ui` | 4200 | Angular dashboard for policy violations and search |

## Tech stack

Java 17+, Spring Boot 3, Apache Kafka, PostgreSQL, MongoDB, Elasticsearch, AWS SNS, Angular 14, Docker.

## Running locally

1. Start infrastructure (Kafka, MongoDB, PostgreSQL, Elasticsearch). Docker Compose files are in
   `ingestion-service/`, `normalizer-retention-service/`, and `search-service/`.
2. Run each Spring Boot service from its folder: `./mvnw spring-boot:run`
3. Run the UI: `cd complyvault-ui && npm install && npm start`, then open http://localhost:4200

## Configuration

Local development defaults are provided. Override them with environment variables instead of
editing config files:

| Variable | Used by | Purpose |
|---|---|---|
| `DB_PASSWORD` | policy-engine | PostgreSQL password |
| `ADMIN_PASSWORD` | policy-engine | Basic-auth admin password |
| `ELASTICSEARCH_PASSWORD` | search-service | Elasticsearch password |
| `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `SNS_TOPIC_ARN` | policy-engine | SNS violation alerts (set `notification.enabled=false` to run without AWS) |

Never commit real credentials.

## Team

Built as a team project.

- **Vivek Sharma** — Policy Engine (original design and implementation), Angular UI for the dashboard and Policy Engine
- **Rajesh Challa** — Policy Engine refactoring, logging, and unit tests; Search UI
- **Naveen Balaji C R** — Audit integration and AWS SNS alerts in the Policy Engine
- **Manan Kumar** — Search service
- Ingestion, Normalizer & Retention, and Audit services were built by teammates.
