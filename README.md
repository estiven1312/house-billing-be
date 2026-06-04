# House Bills BE

Backend system for managing household bills and shared expenses in a house or property with multiple tenants.

## Overview

**House Bills** allows you to register properties, tenants, and utility bills (water, electricity, gas, internet, etc.), and split the amounts among tenants using different charge strategies:

- **GENERAL** – divided equally among all tenants.
- **PER_CONSUME** – based on each tenant's individual consumption.
- **PROPORTIONAL** – proportional to consumption against a fixed total.
- **PER_TEENANT** – fixed amount per tenant.

It supports fixed and variable fees, and tracks monthly billing cycles, payments, and per-tenant consumption declarations.

## Tech Stack

- Java 26
- Spring Boot 4.0.6 (WebFlux reactive)
- MongoDB (reactive driver)
- Gradle 9.4.1 (Kotlin DSL)
- DDD (Domain-Driven Design) architecture

## Project Structure

```
src/main/java/pe/com/peruapps/house_bills_be/
├── HouseBillsBeApplication.java
├── application/              # (pending)
├── domain/                   # Pure domain model
│   ├── vo/                   # Value Objects (Id, Email)
│   ├── enums/                # BillStatus, ChargeType, FeeMode, PaymentStatus, Role
│   ├── Bill.java             # Bill template with items
│   ├── BillItem.java         # Line item within a bill
│   ├── BillMonthly.java      # Monthly bill snapshot
│   ├── BillMonthlyItem.java  # Item within a monthly snapshot
│   ├── BillType.java         # Bill type descriptor
│   ├── Property.java         # Property entity
│   ├── Teenant.java          # Tenant entity
│   ├── TeenantBillMonthly.java       # Per-tenant monthly breakdown
│   ├── TeenantBillMonthlyItem.java   # Per-tenant fee item
│   └── User.java             # User entity
└── infrastructure/           # (pending)
    ├── input/                # Web layer (controllers, routers)
    └── output/               # Persistence, messaging
        ├── kafka/
        └── persistence/
```

## Requirements

- JDK 26+
- MongoDB (running on `localhost:27017`)
- Gradle (or use the wrapper `./gradlew`)

## Configuration

Database settings in `src/main/resources/application.yaml`:

```yaml
spring:
  data:
    mongodb:
      host: localhost
      port: 27017
      database: house_bills_db
      username: root
      password: example
```

## Running

```bash
./gradlew bootRun
```

## Project Status

**Early development stage.** Only the domain model is implemented:
- Value objects and enums are defined.
- Domain entities are modeled with validation and factory methods.
- The persistence, repository, service, and web layers are pending.
