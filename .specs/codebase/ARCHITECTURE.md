# Architecture

## Overview
Single-module Spring Boot REST API. Java reimplementation of CMS COBOL programs **HOSPR210** (pricer) and **HOSDR210** (driver), covering Medicare/Medicaid hospice payment calculations for fiscal years FY1998–FY2021.

## Request Flow

```
POST /api/v1/hospice/price
        │
        ▼
  HospicePricerController        ← validates JSON (Bean Validation), maps to HospiceClaim
        │
        ▼
  DriverService                  ← mirrors HOSDR210: provider lookup, wage index resolution
        │  1. ProviderRepository.findByProviderNumber()
        │  2. WageIndexRepository.findCbsaWageIndex() or findMsaWageIndex()
        │  3. claim.withWageIndexes(provWI, beneWI)
        ▼
  ValidationService              ← validates enriched claim, returns ReturnCode or null
        │
        ▼
  FiscalYearRouter               ← NavigableMap<LocalDate, FyEntry>.floorEntry(fromDate)
        │                          routes to correct strategy + FiscalYearRates in O(log n)
        ▼
  FiscalYearStrategy             ← strategy pattern, one impl per logical FY group
        │  SimplePricerStrategy       FY1998–FY2007 (CHC in full hours, min 8h)
        │  TransitionPricerStrategy   FY2007.1–FY2012 (CHC in 15-min units)
        │  ModernPricerStrategy       FY2013–FY2016 (adds QIP FY2014+)
        │  FullPricerStrategy         FY2016.1–FY2021 (HIGH/LOW RHC split + SIA)
        ▼
  PaymentCalculator              ← pure arithmetic; COBOL ROUNDED = BigDecimal HALF_UP
  RhcSplitCalculator             ← 60-day HIGH/LOW boundary logic (FY2016.1+)
  SiaCalculator                  ← end-of-life add-on per day (FY2016.1+)
```

## Layers

### `api` — HTTP boundary
- `HospicePricerController` — single `POST /price` endpoint, global exception handlers (400/422/500)
- `PricingRequest` / `PricingResponse` — JSON DTOs (Java Records)

### `service` — Orchestration
- `DriverService` — top-level orchestrator (HOSDR210 equivalent)
- `FiscalYearRouter` — FY routing via `NavigableMap<LocalDate, FyEntry>`, built at startup via `@PostConstruct`
- `ValidationService` — validates enriched claim; returns `PricingResult.error(RTC)` or `null` (valid)

### `config` — Startup loading
- `RateProvider` — loads 27 `fy*.yaml` files at startup into `Map<String, FiscalYearRates>`; fails hard if any required FY is missing

### `data` — Reference data
- `ReferenceDataLoader` — `@PostConstruct` that orchestrates loading all flat files
- `CbsaFileParser`, `MsaFileParser`, `ProviderFileParser` — fixed-width flat file parsers
- `WageIndexRepository`, `ProviderRepository` — in-memory, indexed maps (no DB)

### `model` — Domain
All domain types are **immutable Java Records**:
- `HospiceClaim` — input (maps 315-byte BILL-315-DATA COBOL linkage section)
- `PricingResult` — output (pay amounts, return code, RHC day counts, EOL payments)
- `FiscalYearRates` — rate constants for one FY period (LS/NLS for RHC-HIGH, RHC-LOW, CHC, IRC, GIC + QIP variants + feature flags)
- `ReturnCode` — enum covering success codes (00, 73, 74, 75, 77) and error codes (10, 20, 30, 40, 50, 51)
- `ProviderData`, `WageIndexEntry`, `RevenueLineItem`, `RhcSplitResult`, `SiaResult`

### `pricing` — Calculation engine
- `FiscalYearStrategy` — interface with single `calculate(claim, rates)` method
- Four implementations: `SimplePricerStrategy`, `TransitionPricerStrategy`, `ModernPricerStrategy`, `FullPricerStrategy`
- `PaymentCalculator` — static pure-math helpers; 2dp HALF_UP throughout
- `RhcSplitCalculator` — computes prior-service days and applies HIGH/LOW boundary
- `SiaCalculator` — computes SIA per-day amounts for up to 7 EOL days

## Key Design Decisions

| Decision | Rationale |
|---|---|
| Strategy pattern per FY group | Eliminates 5 000-line COBOL paragraph-per-FY pattern |
| `NavigableMap.floorEntry()` for FY routing | O(log n) replacement for COBOL sequential IF chain |
| Java Records for all domain types | Immutability — matches COBOL working-storage read-only semantics |
| `BigDecimal` HALF_UP 2dp everywhere | 1:1 match with COBOL `COMPUTE … ROUNDED` |
| In-memory repositories | No DB dependency — mirrors COBOL in-memory table approach |
| Fail-fast startup | Missing rate files or reference data → `IllegalStateException` on boot |

## Revenue Code Mapping

| Revenue Code | Care Type | COBOL Field |
|---|---|---|
| 0651 | RHC (Routine Home Care) | BILL-LINE-ITEM1 |
| 0652 | CHC (Continuous Home Care) | BILL-LINE-ITEM2 |
| 0655 | IRC (Inpatient Respite Care) | BILL-LINE-ITEM3 |
| 0656 | GIC (General Inpatient Care) | BILL-LINE-ITEM4 |
