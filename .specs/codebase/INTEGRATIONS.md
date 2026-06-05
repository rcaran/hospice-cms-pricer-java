# Integrations

## External Systems

### None (no outbound calls)
This service makes no outbound HTTP or network calls at runtime. All data is loaded from the local filesystem at startup.

---

## Input Files (read at startup)

All files are read once at startup via `@PostConstruct` in `ReferenceDataLoader` and `RateProvider`. After loading, all data lives in-memory.

### Reference Data Flat Files

| Config Key | Default Classpath Path | Format | Description |
|---|---|---|---|
| `hospice.data.cbsa-file` | `classpath:data/CBSA2021` | Fixed-width | CBSA wage index, ~7,478 records, FY2006–FY2021 |
| `hospice.data.msa-file` | `classpath:data/MSAFILE` | Fixed-width | Legacy MSA wage index, pre-2006 claims |
| `hospice.data.provider-file` | `classpath:data/PROVFILE` | Fixed-width (240-byte, 3×80-byte segments) | Provider master, up to 2,400 entries |

Paths are configurable in `application.yaml` and can be overridden via `@TestPropertySource` in tests (e.g., `PROVFILE-TEST`).

### Fiscal Year Rate Files

| Config Key | Default Path | Format | Count |
|---|---|---|---|
| `hospice.rates.base-path` | `classpath:rates/` | YAML | 27 files (FY1998–FY2021) |

File naming: `fy<year>.yaml`, with mid-year updates as `fy2001a.yaml`, `fy2007_1.yaml`, `fy2016_1.yaml`.

All 27 files are **required**; missing any one causes startup to fail with `IllegalStateException`.

---

## Exposed API

### REST Endpoint
| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/api/v1/hospice/price` | None | Prices a single hospice claim |

### API Documentation
| Path | Description |
|---|---|
| `/swagger-ui/index.html` | Swagger UI (springdoc-openapi) |
| `/v3/api-docs` | OpenAPI 3 JSON spec |

---

## COBOL Regression Fixtures (test-time only)

`CobolRatefileRestAssuredParityTest` reads COBOL-generated fixture files at test execution time:

| File | Location | Purpose |
|---|---|---|
| `BILLFILE` | `../hospice-pricer-cobol/run/BILLFILE` | Input claim records (COBOL-generated) |
| `RATEFILE` | `../hospice-pricer-cobol/run/RATEFILE` | Expected output from COBOL run |

These files are produced by running the original COBOL programs and live in a **sibling repository** (`hospice-pricer-cobol`). Tests skip gracefully if files are absent.

---

## Configuration Reference

```yaml
server:
  port: 8080

spring:
  application:
    name: hospice-pricer-api

hospice:
  data:
    cbsa-file: classpath:data/CBSA2021
    msa-file: classpath:data/MSAFILE
    provider-file: classpath:data/PROVFILE
  rates:
    base-path: classpath:rates/
```
