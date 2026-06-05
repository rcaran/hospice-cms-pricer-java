# Concerns

## Fragile / High-Risk Areas

### 1. Startup Fail-Fast on Missing Data
**Risk: HIGH**
`RateProvider` and `ReferenceDataLoader` throw `IllegalStateException` if any required file is missing. This is intentional, but means:
- Deploying without all 27 FY rate files → app won't start
- Deploying with a missing/corrupt `CBSA2021`, `MSAFILE`, or `PROVFILE` → app won't start
- **Impact when modifying:** Any change to rate file format, naming, or required FY list requires updating `RateProvider.validateAllFiscalYears()` and the actual YAML files.

### 2. FY Rate YAML Structure
**Risk: MEDIUM**
`RateProvider.parseRates()` parses YAML maps by key name. The structure is brittle — a typo or missing key in any of the 27 YAML files causes a startup `NullPointerException` or `ClassCastException`.
- **Impact when modifying:** Adding new fields to `FiscalYearRates` requires updating ALL 27 YAML files and the parser.

### 3. `FiscalYearRouter` Route Map
**Risk: MEDIUM**
The `@PostConstruct buildRouteMap()` method hardcodes the FY-to-strategy mapping (date boundaries, strategy assignments). Mid-year updates (FY2001A, FY2007_1, FY2016_1) have non-obvious key dates.
- **Impact when modifying:** Adding a new FY requires adding the entry here, adding the YAML file, and adding it to `validateAllFiscalYears()`.

### 4. COBOL Regression Tests — External Dependency
**Risk: LOW (test only)**
`CobolRatefileRestAssuredParityTest` depends on fixture files from a sibling `hospice-pricer-cobol` repository. If `BILLFILE`/`RATEFILE` are absent, tests skip — but this means CI pipelines without the sibling repo get silent partial coverage.
- **Impact when modifying:** Changes to `BillfileScenarioLoader` or `RatefileExpectationParser` can break all parameterized parity cases at once.

### 5. Fixed-Width File Parsing
**Risk: MEDIUM**
The three flat file parsers (`CbsaFileParser`, `MsaFileParser`, `ProviderFileParser`) use hard-coded byte offsets derived from COBOL PIC clauses. Any format change to the reference data files invalidates the parsers silently (wrong data, not an error).
- **Impact when modifying:** Test with `FileParserTest` on any structural change; document byte offsets.

### 6. `ProviderRepository` Date Logic
**Risk: MEDIUM**
The `findByProviderNumber` method has a special COBOL-compatibility check: if a provider's effective date is before 2005-10-01 but the claim date is after 2005-09-30, it returns `ERROR_51`. This mimics a COBOL edge case and is easy to accidentally break in refactoring.

### 7. CHC Unit Semantics Changed Between FY Groups
**Risk: MEDIUM**
- FY1998–FY2007: CHC units = **full hours** (minimum 8 → `ERROR_20` if fewer)
- FY2007.1+: CHC units = **15-minute quarter-hours**
The feature flags `hasMinChc8Hours` and `chcIn15MinUnits` on `FiscalYearRates` control this. A wrong flag assignment in a YAML file produces silently wrong payments.

### 8. `RhcSplitCalculator` Prior-Service Days
**Risk: HIGH**
The 60-day HIGH/LOW split in `FullPricerStrategy` depends on `RhcSplitCalculator.computePriorSvcDays()`, which uses `claim.priorBenefitDays()` and `claim.priorBenefitDays2()`. The semantics of these two fields (what counts as "prior days") are subtle and COBOL-derived. Incorrect inputs yield wrong HIGH/LOW classification.

---

## Technical Debt

| Item | Severity | Notes |
|---|---|---|
| No OpenTelemetry / distributed tracing | LOW | Not needed for current use, but adds value for production |
| No actuator / health endpoint | LOW | Spring Boot Actuator not included; useful for production readiness |
| Rate file parsing is not type-safe | MEDIUM | `Map<String,Object>` YAML parse; no schema validation |
| All fiscal year coverage ends at FY2021 | KNOWN | Adding FY2022+ requires new YAML + strategy + router entry |

---

## What to Check Before Modifying

| Area | Before touching… |
|---|---|
| `FiscalYearRates` record | Update all 27 YAML files + `RateProvider.parseRates()` + tests |
| `FiscalYearRouter.buildRouteMap()` | Verify date boundaries in COBOL source; check mid-year transitions |
| `FullPricerStrategy` / `RhcSplitCalculator` | Run `CobolParityRegressionTest` + `CobolRatefileRestAssuredParityTest` |
| `PaymentCalculator` | Rounding must stay `HALF_UP` 2dp; any change breaks parity tests |
| File parsers | Match against COBOL PIC clause byte offsets in original COBOL source |
| `ValidationService` | Return codes are part of the public API contract; consumers depend on exact RTC values |
