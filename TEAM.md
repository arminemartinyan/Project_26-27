# Team structure and contributions

![Team roles](team.png)

| Member | Role | Responsibilities | Deliverables |
|---|---|---|---|
| Tigran Asatryan | Backend developer | Domain model, REST controllers, pricing engine, transactional pool updates, tests and technical documentation | Spring Boot API, pricing logic, PostgreSQL schema, tests, README |
| Armine Martinyan | Database / integration contributor | Database design, data validation, deployment configuration and external service research | SQL schema, Docker setup, integration specifications |
| Iren Narinjyan | Project coordination | Requirements, user scenarios, report coordination and demonstration preparation | Use cases, diagrams, presentation |

Shared interface: the database schema (`src/main/resources/db/migration`) and the REST API contract. Changes to either are
agreed between the backend developer and the database contributor first.

Each member writes an individual report that describes the whole project and explains that member's own contribution in detail.
