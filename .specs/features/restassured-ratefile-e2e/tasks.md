# Tasks — Rest Assured RATEFILE Parity

## Goal

Implement a Rest Assured E2E suite that validates the Java API against the 45 COBOL golden results stored in `RATEFILE`.

## Tasks

### T1 — Add Rest Assured test support

- **What:** Add the Rest Assured dependency and create a Spring Boot test base using `RANDOM_PORT`.
- **Where:** `hospice-pricer-api/pom.xml`, `src/test/java/com/cms/hospice/...`
- **Done when:** A smoke test can call `POST /api/v1/hospice/price` with Rest Assured.
- **Verification:** `mvn test -Dtest=<rest-assured-smoke-test>`

### T2 — Model the 45 request fixtures

- **What:** Create a data-driven fixture source keyed by COBOL case ID.
- **Where:** `src/test/resources/` and/or `src/test/java/com/cms/hospice/regression/fixtures/`
- **Done when:** The fixture source can provide all 45 requests without hard-coding 45 test methods.
- **Verification:** Unit test for fixture loader returns 45 distinct case IDs.

### T3 — Parse RATEFILE into expected results

- **What:** Implement a parser for the COBOL output file.
- **Where:** `src/test/java/com/cms/hospice/regression/support/` and `src/test/resources/` as needed
- **Done when:** A parser test reads 45 records and exposes case ID, RTC, total, and slot payments.
- **Verification:** Unit test asserting record count and selected known cases (`TC01`, `TC23-MLT`, `TC41-10C`).

### T4 — Build the parameterized Rest Assured parity suite

- **What:** Join request fixtures and parsed expectations into one parameterized E2E suite.
- **Where:** `src/test/java/com/cms/hospice/regression/`
- **Done when:** Each scenario runs as an individual parameterized test with clear case-ID labeling.
- **Verification:** `mvn test -Dtest=<rest-assured-parity-suite>`

### T5 — Close strict parity gaps

- **What:** Identify and correct Java-vs-COBOL mismatches exposed by the new suite.
- **Where:** Pricing logic and/or request-to-claim translation code, depending on the failing path.
- **Done when:** All 45 cases pass using `RATEFILE` as the golden file.
- **Verification:** `mvn test -Dtest=<rest-assured-parity-suite>` passes green.

### T6 — Replace or retire duplicated MockMvc parity assertions

- **What:** Reduce duplication between the current `MockMvc` parity suite and the new Rest Assured suite.
- **Where:** `src/test/java/com/cms/hospice/regression/`
- **Done when:** There is one clearly designated golden parity suite and no conflicting expected-value sources.
- **Verification:** `mvn test` and review of test inventory.

## Execution Order

1. `T1`
2. `T2`
3. `T3`
4. `T4`
5. `T5`
6. `T6`

## Exit Gate

- `mvn test -Dtest=<rest-assured-parity-suite>`
- `mvn verify`