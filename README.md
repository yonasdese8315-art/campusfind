# CampusFind

CampusFind is Bahir Dar University’s lost-and-found management system. Users report items, submit ownership claims and coordinate verified handovers with officers.

## Stack

- Spring Boot, Java 25, Spring Security, JWT and Spring Data JPA
- Vue 3, Vite and Vue Router
- Microsoft SQL Server

## Start

Follow [Getting Started](docs/Getting-Started.md) for prerequisites, environment variables and startup. A new database needs only `database/00_COMPLETE_SETUP.sql`. For an existing database, read the [Database Guide](docs/database/Database-Guide.md) before making changes.

## Documentation

The [documentation index](docs/README.md) links the system guide, API reference, database guide and testing instructions. Historical guides are preserved in [docs/archive](docs/archive/README.md).

## Project layout

- src - backend and tests
- frontend - Vue application and tests
- database - complete fresh setup script
- docs - current guides and historical material
- scripts - optional setup, testing and legacy helpers
- postman - API testing resources
- presentations - presentation materials
- uploads - runtime files, including private evidence
