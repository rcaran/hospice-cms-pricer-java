# Conventions

## Language & Style
- **Java 21** — use records, pattern matching, text blocks, sealed types where appropriate
- **Java Records** for all domain/model types (immutable by design)
- Constructor injection only — no field injection (`@Autowired` on fields)
- No Lombok — verbose is fine given record prevalence

## Domain Modeling
- All monetary values: `BigDecimal`, scale 2, `RoundingMode.HALF_UP` — matches COBOL `COMPUTE … ROUNDED`
- Dates: `LocalDate` everywhere, no `Date` / `Calendar`
- Return codes: always via `ReturnCode` enum, never raw string literals
- COBOL traceability: add comments referencing the original paragraph (e.g., `// mirrors HOSDR210 0700-GET-PROVIDER`)

## Naming
- Packages follow `com.cms.hospice.<layer>` — `api`, `config`, `data`, `model`, `pricing`, `service`
- File parsers named `<Entity>FileParser.java`
- Repositories named `<Entity>Repository.java`
- Strategies named `<Descriptor>PricerStrategy.java`
- COBOL field names preserved as JavaDoc comments on record components (e.g., `// BILL-FROM-DATE`)

## Error Handling
- Business errors (RTC 10–51) return HTTP 200 with a non-zero `returnCode` in the body — **do not throw exceptions for business logic failures**
- Validation failures (missing/invalid fields) → HTTP 400 via `MethodArgumentNotValidException` handler
- Date parse failure → HTTP 422
- Unexpected exceptions → HTTP 500 with `ErrorResponse` body
- `PricingResult.error(ReturnCode)` factory — always use this for error results

## Startup
- All reference data and rate files loaded at startup via `@PostConstruct`
- Missing required data → `IllegalStateException` (fail fast, never silently degrade)
- Rate validation: all 27 FY entries checked; any missing → startup failure

## Testing
- Unit tests: `src/test/java/.../` mirroring the source package structure
- Integration tests extend `AbstractRestAssuredIntegrationTest` (Spring context, RANDOM_PORT)
- Test data override: `PROVFILE-TEST` used in integration tests via `@TestPropertySource`
- Regression tests use COBOL fixture files (`BILLFILE`, `RATEFILE`) from the sibling `hospice-pricer-cobol/run/` directory
- Payment tolerance in parity tests: ±$0.01 (`BigDecimal.valueOf(0.01)`)
- Return codes: exact string equality in all tests

## Git / Commits
- Atomic commits per feature/fix
- No generated files in source control (`.gitignore` covers `target/`, `*.class`, `*.jar`, `*.exec`)
