# Notification Service — High Level Design

## Table of Contents
- [Overview](#overview)
- [System Architecture](#system-architecture)
- [Core Components](#core-components)
- [Data Flows](#data-flows)
- [Database Design](#database-design)
- [Kafka Design](#kafka-design)
- [API Reference](#api-reference)
- [Design Decisions](#design-decisions)
- [Future Extension Points](#future-extension-points)

---

## Overview

The Notification Service is a Spring Boot application responsible for sending email notifications asynchronously. It decouples the HTTP request lifecycle from the actual email delivery using Kafka as a message broker, persists all notification attempts in PostgreSQL, and supports reusable templates with dynamic placeholder resolution and per-user notification preferences.

---

## System Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                        CLIENTS                                  │
│         (Web App / Mobile App / Internal Microservices)         │
└─────────────────────────┬───────────────────────────────────────┘
                          │ REST API
                          ▼
┌─────────────────────────────────────────────────────────────────┐
│                  NOTIFICATION SERVICE                           │
│                                                                 │
│  ┌─────────────┐   ┌─────────────┐   ┌──────────────────────┐  │
│  │ Notification│   │  Template   │   │  User Preference     │  │
│  │ Controller  │   │ Controller  │   │  Controller          │  │
│  └──────┬──────┘   └──────┬──────┘   └──────────┬───────────┘  │
│         │                 │                      │              │
│  ┌──────▼──────┐   ┌──────▼──────┐   ┌──────────▼───────────┐  │
│  │ Notification│   │  Template   │   │  UserPreference      │  │
│  │  Service    │   │  Service    │   │  Service             │  │
│  └──────┬──────┘   └──────┬──────┘   └──────────┬───────────┘  │
│         │                 │                      │              │
│  ┌──────▼──────┐          │                      │              │
│  │   Email     │          │                      │              │
│  │  Producer   │          │                      │              │
│  └──────┬──────┘          │                      │              │
└─────────┼─────────────────┼──────────────────────┼─────────────┘
          │                 │                      │
          ▼                 ▼                      ▼
    ┌───────────┐    ┌──────────────┐      ┌──────────────┐
    │   Kafka   │    │  PostgreSQL  │      │  PostgreSQL  │
    │  (Topic)  │    │  (templates) │      │(preferences) │
    └─────┬─────┘    └──────────────┘      └──────────────┘
          │
          ▼
   ┌─────────────┐
   │   Email     │
   │  Consumer   │
   └──────┬──────┘
          │
   ┌──────▼──────┐
   │   Email     │
   │  Service    │
   └──────┬──────┘
          │
    ┌─────┴──────┐
    ▼            ▼
┌────────┐  ┌──────────────┐
│Postgres│  │ SMTP Server  │
│ (logs) │  │(Gmail / SES) │
└────────┘  └──────────────┘
```

---

## Core Components

| Component | Responsibility |
|---|---|
| `NotificationController` | Accepts email send requests, delegates to service |
| `TemplateController` | CRUD operations for notification templates |
| `UserPreferenceController` | Manage per-user notification preferences |
| `NotificationService` | Orchestrates preference check and Kafka publish |
| `TemplateService` | Fetches templates, resolves `{{placeholder}}` variables |
| `UserPreferenceService` | Reads/writes user preferences, exposes `isEmailEnabled()` |
| `EmailProducer` | Publishes `EmailRequest` to Kafka topic |
| `EmailConsumer` | Listens on Kafka topic, triggers email sending |
| `EmailService` | Sends email via SMTP, logs result to PostgreSQL |

---

## Data Flows

### Direct Email — `POST /api/notifications/email`

```
Client ──► Controller ──► NotificationService
                               │
                    check preference (emailEnabled?)
                               │
                         NO ──►  drop silently
                               │
                         YES ──► EmailProducer
                                      │
                                      ▼
                               Kafka Topic
                            (email-notifications)
                                      │
                               [async handoff]
                               202 Accepted ──► Client
                                      │
                                      ▼
                               EmailConsumer
                                      │
                                      ▼
                               EmailService
                               │           │
                          save PENDING   send SMTP
                               │           │
                          update log    success?
                               │        YES → SENT
                               │        NO  → FAILED
                               ▼
                           PostgreSQL
                          (notification_log)
```

### Template-based Email — `POST /api/notifications/email/template`

```
Client ──► Controller ──► NotificationService
                               │
                    ┌──────────▼──────────┐
                    │   TemplateService   │
                    │  fetch by name      │
                    │  resolve {{vars}}   │
                    └──────────┬──────────┘
                               │
                    check preference (emailEnabled?)
                               │
                          EmailProducer ──► Kafka ──► (same as direct flow)
```

---

## Database Design

```
┌──────────────────────┐     ┌──────────────────────┐     ┌──────────────────────┐
│   notification_log   │     │ notification_template │     │   user_preference    │
│──────────────────────│     │──────────────────────│     │──────────────────────│
│ id          BIGINT   │     │ id          BIGINT   │     │ id          BIGINT   │
│ recipient   VARCHAR  │     │ name        VARCHAR  │     │ user_id     VARCHAR  │
│ subject     VARCHAR  │     │ subject     VARCHAR  │     │ email_enabled BOOL   │
│ body        TEXT     │     │ body        TEXT     │     │ opted_out   VARCHAR  │
│ status      ENUM     │     │ created_at  TIMESTAMP│     │ created_at TIMESTAMP │
│ error_msg   VARCHAR  │     │ updated_at  TIMESTAMP│     │ updated_at TIMESTAMP │
│ created_at  TIMESTAMP│     └──────────────────────┘     └──────────────────────┘
│ updated_at  TIMESTAMP│
└──────────────────────┘

status ENUM: PENDING → SENT
                     → FAILED
```

### Notes
- `notification_log` — audit trail for every send attempt regardless of outcome
- `notification_template` — reusable templates with `{{placeholder}}` syntax in subject and body
- `user_preference` — `opted_out_categories` stored as comma-separated string e.g. `MARKETING,PROMOTIONS`

---

## Kafka Design

```
Topic: email-notifications
├── Partition 0  ──► Consumer (notification-group)
├── Partition 1  ──► Consumer (notification-group)
└── Partition 2  ──► Consumer (notification-group)

Producer key = recipient email
(ensures same recipient always goes to same partition — ordered delivery per user)
```

- **Partitions:** 3 (allows parallel consumption)
- **Consumer group:** `notification-group`
- **Serialization:** JSON via `JsonSerializer` / `JsonDeserializer`
- **Offset reset:** `earliest` — no messages missed on consumer restart

---

## API Reference

### Notifications
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/notifications/email` | Send a direct email |
| POST | `/api/notifications/email/template` | Send email using a saved template |
| GET | `/api/notifications/logs` | Get all notification logs |
| GET | `/api/notifications/logs/status/{status}` | Filter logs by PENDING / SENT / FAILED |

### Templates
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/templates` | Create a new template |
| GET | `/api/templates` | List all templates |
| GET | `/api/templates/{id}` | Get template by ID |
| GET | `/api/templates/name/{name}` | Get template by name |
| PUT | `/api/templates/{id}` | Update a template |
| DELETE | `/api/templates/{id}` | Delete a template |

### Preferences
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/preferences` | Create or update user preference |
| GET | `/api/preferences` | List all preferences |
| GET | `/api/preferences/{userId}` | Get preference for a user |
| DELETE | `/api/preferences/{userId}` | Delete user preference |

---

## Design Decisions

| Decision | Reason |
|---|---|
| Kafka for email sending | Decouples HTTP response from SMTP latency — client gets 202 instantly |
| Preference check before Kafka publish | Avoids putting unwanted messages on the queue at all |
| Templates stored in DB | Can be updated at runtime without redeployment |
| Log every attempt with PENDING first | Full audit trail — if app crashes mid-send, PENDING records are recoverable |
| Producer key = recipient email | Guarantees ordered delivery per recipient across partitions |
| `isEmailEnabled` defaults to true | New users with no preference set still receive notifications |

---

## Future Extension Points

```
Current                          Future
───────                          ──────
Email only          ──►          SMS, Push, WhatsApp (new consumers per channel)
Single instance     ──►          Horizontal scaling (more Kafka partitions + consumers)
No retry            ──►          Scheduled job to reprocess FAILED / PENDING logs
No rate limiting    ──►          Redis-based rate limiter before Kafka publish
Plain text email    ──►          HTML templates with Thymeleaf
Hardcoded secrets   ──►          HashiCorp Vault for externalized config
No auth             ──►          Spring Security + JWT for API protection
```
