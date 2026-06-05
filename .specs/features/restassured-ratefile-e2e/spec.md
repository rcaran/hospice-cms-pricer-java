# Rest Assured E2E — Strict RATEFILE Parity

**Status:** Planned (2026-04-25)

## Objective

Create an end-to-end test suite for `POST /api/v1/hospice/price` using Rest Assured,
driven by the 45 scenarios generated in `hospice-pricer-cobol/test/GENDATA.cbl`, with
expected results taken directly from `hospice-pricer-cobol/run/RATEFILE`.

The target outcome is stricter than the current `MockMvc` parity suite: every API test
must assert the same observable result as the COBOL output record in `RATEFILE`.

## Verified Context

- `GENDATA.cbl` produces 45 executable scenarios, not 41 logical names, because the suite includes `TC08B`, `TC27A`, `TC27B`, `TC28A`, `TC28B`, `TC29A`, and `TC29B` in addition to `TC01-TC41`.
- `RATEFILE` currently contains 45 records.
- The existing Java integration suite is `MockMvc`-based: `src/test/java/com/cms/hospice/regression/CobolParityIntegrationTest.java`.
- The current project state explicitly accepts 12 Java-vs-COBOL divergences caused by COBOL slot routing (`REV1 -> 0651`, `REV2 -> 0652`, etc.) versus Java revenue-code routing.
- The new request requires strict equality with `RATEFILE`, so those divergences must be treated as a gap to close, not as acceptable variance.

## Requirements

### Functional

- `REQ-01` The suite must exercise the real HTTP endpoint `POST /api/v1/hospice/price` with Rest Assured.
- `REQ-02` The suite must cover all 45 scenarios represented in `RATEFILE`, preserving the original test-case IDs (`TC01`, `TC05-QIP`, `TC27A`, etc.).
- `REQ-03` For each scenario, the expected values must be sourced from `RATEFILE`, not duplicated as hand-maintained literals in Java test methods.
- `REQ-04` The suite must compare, at minimum, `returnCode` and `payAmountTotal` for every case.
- `REQ-05` When the `RATEFILE` record exposes per-slot payment amounts, the suite must also compare `payAmt1`, `payAmt2`, `payAmt3`, and `payAmt4` to the corresponding API fields.
- `REQ-06` The suite must use the same provider and wage-index reference files used by the existing integration tests so that failures isolate parity issues rather than fixture drift.
- `REQ-07` The suite must make the case ID visible in test names and assertion failures.

### Parity Constraints

- `REQ-08` The suite must treat `RATEFILE` as the golden source for all 45 cases, including the 12 slot-routing cases currently documented as Java-correct but COBOL-different.
- `REQ-09` If the current Java API does not match `RATEFILE` for any scenario, the test plan must surface that as a failing parity requirement rather than redefining the expected value.
- `REQ-10` Monetary assertions must use a documented tolerance, defaulting to `0.01` unless execution proves that `0.02` is still required for stable parity.

### Maintainability

- `REQ-11` Scenario inputs must be externalized into fixtures or a manifest so the suite is data-driven rather than 45 hand-coded Rest Assured methods.
- `REQ-12` The `RATEFILE` parsing logic must be encapsulated in a dedicated test utility so record slicing rules are documented once.
- `REQ-13` Adding or regenerating COBOL cases must require only fixture regeneration plus test execution, not editing assertion code across many tests.

## Proposed Test Design

### Test Harness

- Spring Boot integration test with `webEnvironment = RANDOM_PORT`
- Rest Assured configured with the injected local port
- Real application context and real reference files (`CBSA2021`, `MSAFILE`, `PROVFILE-TEST` or a new parity-specific provider file if needed)

### Data Sources

- **Input source:** a generated scenario manifest derived from the bill definitions in `GENDATA.cbl`
- **Expected source:** a parser over `hospice-pricer-cobol/run/RATEFILE`
- **Join key:** test-case identifier embedded at the end of each COBOL record (`TC01`, `TC07-SIA`, `TC41-10C`, etc.)

### Suite Shape

- One parameterized Rest Assured test method reading `Stream<Scenario>`
- Scenario object contains:
  - case ID
  - request payload for the API
  - expected payments extracted from `RATEFILE`
  - expected return code
  - optional phase/category label for diagnostics

### Assertion Strategy

- Always assert HTTP `200` for business-result scenarios mirrored from COBOL
- Assert `returnCode` exact match
- Assert `payAmountTotal` against `RATEFILE`
- Assert individual `payAmt1..payAmt4` when present in the parsed record
- Add a custom assertion message that includes case ID, fiscal year context, and serialized request payload

## Implementation Strategy

### Workstream A — Test Infrastructure

- Add Rest Assured test dependency to `pom.xml`
- Create a reusable Rest Assured base test for local port and JSON serialization

### Workstream B — Fixture Modeling

- Create a Java-side fixture manifest for the 45 API requests, using the Cobol test-case IDs as primary keys
- Prefer generating this manifest from a structured source instead of manually maintaining 45 request strings

### Workstream C — RATEFILE Golden Parser

- Implement a parser that can safely read the trimmed LINE SEQUENTIAL `RATEFILE`
- Extract at least: case ID, total payment, return code, and slot payment amounts
- Document any positional assumptions discovered during implementation

### Workstream D — Parity Execution

- Implement a parameterized Rest Assured suite that joins request fixtures with parsed `RATEFILE` expectations
- Run the full suite and produce a mismatch report

### Workstream E — Gap Closure

- Resolve the currently documented 12 slot-routing mismatches so the Java API can satisfy strict `RATEFILE` parity
- Re-run the Rest Assured suite until all 45 cases pass against the COBOL golden file

## Risks / Open Questions

- **RISK-01** The current project state says 12 cases intentionally differ from COBOL because Java routes by revenue code instead of slot position. Strict `RATEFILE` parity cannot be achieved without either changing the API behavior or introducing a COBOL-slot compatibility layer in test fixture translation.
- **RISK-02** `RATEFILE` is LINE SEQUENTIAL and trimmed; field extraction near the end of the record must be validated carefully to avoid false mismatches.
- **RISK-03** The existing request model is JSON-native, while `GENDATA.cbl` is slot-native. A direct 1:1 mapping for multi-line and legacy cases needs an explicit normalization rule.

## Acceptance Criteria

- All 45 COBOL-generated scenarios are represented in a data-driven Rest Assured suite.
- The suite reads expectations from `RATEFILE` instead of hard-coded numeric literals.
- Every case is reported by its COBOL test-case ID.
- The suite fails on any deviation from `RATEFILE`.
- The final validation command documents how to run only the Rest Assured parity suite and how to run the full Maven verification flow.