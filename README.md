# House Bills BE

Backend for managing household bills and shared expenses in a property with several tenants.

## Overview

An administrator registers properties, tenants and utility bills (water, electricity, gas, internet, etc.). Every month a billing period is opened, tenants report their meter readings, and the invoice amount is split among tenants using the charge type of each bill item:

- **GENERAL** – divided equally among all tenants.
- **PER_CONSUME** – fee multiplied by each tenant's consumption.
- **PROPORTIONAL** – fee split in proportion to each tenant's share of the total consumption.
- **PER_TENANT** – fixed amount per tenant (named `PER_TEENANT` in code; rename pending).

Items can have a fixed or a variable fee (`FeeMode`). The difference between the real invoice and the sum of calculated fees is distributed among tenants.

## Tech Stack

- Java 26
- Spring Boot 4.0.6 (WebFlux, reactive)
- MongoDB (reactive driver)
- Gradle 9.4.1 (Kotlin DSL)
- Lombok
- Clean / Hexagonal Architecture with DDD

## Project Structure

```
src/main/java/pe/com/peruapps/house_bills_be/
├── HouseBillsBeApplication.java
├── domain/                  # Pure domain model, no framework code
│   ├── entity/              # Property, Tenant, Contract, User, Bill, BillMonthly, TenantBillMonthly, ...
│   ├── vo/                  # Id, Email, PhoneNumber
│   ├── enums/               # ChargeType, FeeMode, BillStatus, PaymentStatus, TenantBillStatus, Role, ...
│   ├── service/             # Domain services (tenant bill calculation)
│   └── port/                # Output ports implemented by infrastructure
├── application/
│   ├── use_case/            # Input ports (use case interfaces)
│   ├── service/             # Use case implementations
│   ├── command/             # Write requests (records)
│   └── query/               # Read requests (records)
├── infrastructure/
│   ├── input/               # Entry points: web, scheduler
│   ├── output/              # Adapters: persistence (MongoDB)
│   └── config/              # Spring configuration
└── boot/                    # Application bootstrap
```

Dependencies point inward only: `infrastructure -> application -> domain`.

## Documentation

- [Request flows](docs/flows/README.md): authentication, user management, property search, monthly billing period.

## Requirements

- JDK 26+
- MongoDB running on `localhost:27017`
- Gradle wrapper (`./gradlew`)

## Configuration

`src/main/resources/application.yaml`:

```yaml
spring:
  mongodb:
    host: localhost
    port: 27017
    database: house_bills_db
    username: <user>
    password: <password>
billing:
  zone: America/Lima          # business time zone that decides the current month
  monthly-period:
    cron: "0 5 0 1 * *"       # opens the new billing period on the 1st at 00:05
```

## Running

```bash
./gradlew bootRun     # run the application
./gradlew test        # run the tests
./gradlew check       # full verification
```

## Project Status

Early development.

- **Done**: domain model (entities, value objects, charge type calculation, tenant bill calculator); use cases to create and search properties, create bills and open monthly billing periods; monthly period scheduler.
- **Pending**: persistence adapters, authentication, REST API, tenant and contract management, invoice and meter reading registration (including extraction from photos and PDFs), bill completion, payments, tests.
