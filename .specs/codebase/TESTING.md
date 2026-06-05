# Testing

## Test Pyramid

```
                ┌──────────────────────────────────────┐
                │  CobolRatefileRestAssuredParityTest   │  HTTP E2E + COBOL fixture files
                │  (parameterized, BILLFILE/RATEFILE)   │  (requires sibling cobol repo)
                └──────────────────────────────────────┘
          ┌────────────────────────────────────────────────┐
          │  RestAssured Integration Tests (SmokeTest,     │  Full Spring context, RANDOM_PORT
          │  ControllerTest, CobolParityRegressionTest*)   │  REST-Assured HTTP requests
          └────────────────────────────────────────────────┘
    ┌──────────────────────────────────────────────────────────┐
    │  Unit Tests                                              │  No Spring context
    │  PaymentCalculator, RhcSplitCalculator, SiaCalculator,  │  JUnit 5 + AssertJ
    │  Strategy, FileParser, ValidationService, FYRouter       │
    └──────────────────────────────────────────────────────────┘
```

*`CobolParityRegressionTest` calls strategy implementations directly (no HTTP), but all rates are hardcoded inline — no Spring context needed.

## Test Classes

### Unit Tests
| Class | What it tests |
|---|---|
| `PaymentCalculatorTest` | `perDiem`, `chcHourly`, `chcFromQuarters` arithmetic; rounding correctness |
| `RhcSplitCalculatorTest` | HIGH/LOW 60-day boundary; prior-service-day computation |
| `SiaCalculatorTest` | SIA per-day amounts for all 7 EOL days |
| `StrategyTest` | Each of the 4 strategies with sample inputs |
| `FileParserTest` | Flat file parsing (CBSA, MSA, PROV fixed-width records) |
| `ValidationServiceTest` | All ReturnCode error paths |
| `FiscalYearRouterTest` | Date routing to correct FY strategy |
| `RateProviderIntegrationTest` | YAML rate file loading + validation (Spring context) |

### Integration Tests (Spring + REST-Assured)
| Class | What it tests |
|---|---|
| `AbstractRestAssuredIntegrationTest` | Base class: `@SpringBootTest(RANDOM_PORT)`, `PROVFILE-TEST` override |
| `HospicePricerControllerTest` | HTTP status codes (200/400/422/500), response body shape |
| `HospicePricerRestAssuredSmokeTest` | Happy-path smoke: RHC all-low → RTC 73, pay > 0 |

### Regression / Parity Tests
| Class | What it tests |
|---|---|
| `CobolParityRegressionTest` | ~15 scenarios, direct strategy calls, hardcoded FY rates; verifies 1:1 COBOL output parity |
| `CobolRatefileRestAssuredParityTest` | Parameterized: loads `BILLFILE` scenarios + `RATEFILE` expectations; sends real HTTP requests and compares all output fields ±$0.01 |
| `BillfileScenarioLoaderTest` | Unit test for BILLFILE parser |
| `RatefileExpectationParserTest` | Unit test for RATEFILE parser |

## Running Tests

```bash
# All tests + coverage check (requires JaCoCo ≥ 85% on pricing.* and service.*)
mvn verify

# Only unit tests (skip integration)
mvn test

# Specific class
mvn test -Dtest=PaymentCalculatorTest
```

## Coverage Gates
JaCoCo `check` goal enforces in `mvn verify`:
- **Package `com.cms.hospice.pricing.*`**: LINE ≥ 85%
- **Package `com.cms.hospice.service.*`**: LINE ≥ 85%

## Test Data
- **`PROVFILE-TEST`** (`src/test/resources/data/`): minimal provider fixture; overrides production `PROVFILE` via `@TestPropertySource` in `AbstractRestAssuredIntegrationTest`
- **`CBSA2021` / `MSAFILE`**: production files reused in integration tests (read-only)
- **`BILLFILE` / `RATEFILE`**: COBOL run artifacts from `../hospice-pricer-cobol/run/`; optional — `CobolRatefileRestAssuredParityTest` is skipped when files are absent

## Tolerance & Assertions
- Monetary comparisons: `±0.01` using `assertThat(actual).isCloseTo(expected, within(TOLERANCE))`
- Return codes: exact string equality
- RHC day counts: exact integer equality
- EOL payment arrays: element-by-element with same ±0.01 tolerance
