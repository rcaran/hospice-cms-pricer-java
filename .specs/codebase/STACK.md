# Stack

## Runtime
| Layer | Technology | Version |
|---|---|---|
| Language | Java | 21 |
| Framework | Spring Boot | 3.3.4 |
| Build | Maven | 3.9+ |

## Key Libraries
| Library | Purpose |
|---|---|
| `spring-boot-starter-web` | REST API (embedded Tomcat) |
| `spring-boot-starter-validation` | Bean Validation (Jakarta) on request DTOs |
| `springdoc-openapi-starter-webmvc-ui` 2.6.0 | OpenAPI 3 + Swagger UI at `/swagger-ui/index.html` |
| `snakeyaml` | YAML parsing for fiscal year rate files at startup |

## Testing
| Library | Version | Role |
|---|---|---|
| `spring-boot-starter-test` | (managed) | JUnit 5, Mockito, AssertJ |
| `rest-assured` | 5.5.1 | HTTP-level integration & regression tests |
| `jacoco-maven-plugin` | 0.8.12 | Coverage enforcement (`mvn verify`) |

## Coverage Gates
JaCoCo enforces ≥ **85% line coverage** on:
- `com.cms.hospice.pricing.*`
- `com.cms.hospice.service.*`

## Build Commands
```bash
# Compile + test + coverage check
mvn verify

# Run dev server
mvn spring-boot:run

# Package JAR
mvn clean package
```

## No Database
There is no database. All state is in-memory, loaded from flat files and YAML at startup.
