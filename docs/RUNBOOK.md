# Notification Service — Runbook

## Prerequisites

- Java 17
- Docker Desktop running
- Gradle (or use `./gradlew` wrapper)
- PostgreSQL running locally on port 5433

---

## 1. Database Setup

Make sure your local PostgreSQL has the database created:

```sql
CREATE DATABASE notification_db;
```

Fix the `retry_count` column if you have existing rows:

```sql
ALTER TABLE notification_log ALTER COLUMN retry_count SET DEFAULT 0;
UPDATE notification_log SET retry_count = 0 WHERE retry_count IS NULL;
ALTER TABLE notification_log ALTER COLUMN retry_count SET NOT NULL;
```

Add indexes for performance:

```sql
CREATE INDEX idx_notification_log_status ON notification_log(status);
CREATE INDEX idx_notification_log_recipient ON notification_log(recipient);
```

---

## 2. Start Infrastructure (Docker)

Starts Redis, Kafka, Zookeeper, Prometheus, Grafana:

```bash
cd ~/Documents/notification-service
docker-compose up -d
```

Verify all containers are running:

```bash
docker ps
```

Expected containers:
- `notification-redis` on port 6379
- `notification-zookeeper` on port 2181
- `notification-kafka` on port 9092
- `notification-prometheus` on port 9090
- `notification-grafana` on port 3000

Stop all containers:

```bash
docker-compose down
```

Stop and wipe volumes:

```bash
docker-compose down -v
```

---

## 3. Configure Gmail App Password

1. Go to [myaccount.google.com/security](https://myaccount.google.com/security) — enable 2-Step Verification
2. Go to [myaccount.google.com/apppasswords](https://myaccount.google.com/apppasswords)
3. Generate app password → select Mail + Other (notification-service)
4. Update `src/main/resources/application.yml`:

```yaml
spring:
  mail:
    username: your-gmail@gmail.com
    password: your-16-char-app-password
```

---

## 4. Run the Application

```bash
./gradlew bootRun
```

App starts on `http://localhost:8080`

---

## 5. Test the APIs

### Send a direct email

```bash
curl -X POST http://localhost:8080/api/notifications/email \
  -H "Content-Type: application/json" \
  -H "X-User-Id: user123" \
  -d '{
    "to": "recipient@example.com",
    "subject": "Hello from Notification Service",
    "body": "This is a test email."
  }'
```

### Create a template

```bash
curl -X POST http://localhost:8080/api/templates \
  -H "Content-Type: application/json" \
  -d '{
    "name": "welcome",
    "subject": "Welcome {{firstName}}!",
    "body": "Hi {{firstName}}, welcome to our platform."
  }'
```

### Send email using a template

```bash
curl -X POST "http://localhost:8080/api/notifications/email/template?userId=user@example.com&templateName=welcome" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Saurabh"
  }'
```

### Set user preference (disable email)

```bash
curl -X POST http://localhost:8080/api/preferences \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user123",
    "emailEnabled": false
  }'
```

### View notification logs

```bash
# All logs
curl http://localhost:8080/api/notifications/logs

# Filter by status: PENDING, SENT, FAILED
curl http://localhost:8080/api/notifications/logs/status/FAILED
```

---

## 6. Rate Limiting

Every request to `/api/notifications/**` is rate limited per user.

- Default: 10 requests per minute per `X-User-Id` header
- Falls back to IP if header is missing
- Returns `429 Too Many Requests` when exceeded
- Remaining tokens returned in `X-Rate-Limit-Remaining` response header

Configure in `application.yml`:

```yaml
notification:
  rate-limit:
    capacity: 10
    refill-tokens: 10
    refill-duration-minutes: 1
```

---

## 7. Actuator — Health & Metrics

| Endpoint | Description |
|---|---|
| `http://localhost:8080/actuator` | All available endpoints |
| `http://localhost:8080/actuator/health` | DB + Kafka + Redis + disk health |
| `http://localhost:8080/actuator/metrics` | All metrics list |
| `http://localhost:8080/actuator/metrics/notification.email.sent` | Emails sent count |
| `http://localhost:8080/actuator/metrics/notification.email.failed` | Emails failed count |
| `http://localhost:8080/actuator/metrics/notification.email.retried` | Retry attempts count |
| `http://localhost:8080/actuator/prometheus` | Prometheus scrape endpoint |
| `http://localhost:8080/actuator/loggers` | View all log levels |
| `http://localhost:8080/actuator/env` | Environment properties |

Change log level at runtime (no restart):

```bash
curl -X POST http://localhost:8080/actuator/loggers/com.example.notificationservice \
  -H "Content-Type: application/json" \
  -d '{"configuredLevel": "DEBUG"}'
```

---

## 8. Prometheus

Open `http://localhost:9090`

Useful queries:
```
notification_email_sent_total
notification_email_failed_total
notification_email_retried_total
http_server_requests_seconds_count
jvm_memory_used_bytes
```

---

## 9. Grafana

1. Open `http://localhost:3000`
2. Login: `admin` / `admin`
3. Add data source:
   - Type: Prometheus
   - URL: `http://notification-prometheus:9090`
   - Click Save & Test
4. Create dashboard → Add panel → use queries from step 8

---

## 10. Retry Scheduler

Failed emails are automatically retried every 5 minutes (configurable).

```yaml
notification:
  retry:
    interval-ms: 300000  # 5 minutes
```

Max retry attempts: 5. After that, records stay as `FAILED` and are no longer picked up.

---

## 11. Infrastructure Overview

```
Your Machine                          Docker
────────────                          ──────
Spring Boot (8080)  ──────────────►  Kafka (9092)
PostgreSQL  (5433)  ◄─────────────   Redis (6379)
                                      Prometheus (9090) ◄── scrapes :8080/actuator/prometheus
                                      Grafana (3000)    ◄── queries Prometheus
```
