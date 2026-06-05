# Structure

```
hospice-cms-pricer-java/
├── .specs/                          # Spec-driven dev artifacts
│   ├── codebase/                    # Brownfield analysis docs (this folder)
│   └── features/                    # Feature specs
├── .gitignore
└── hospice-pricer-api/              # Single Maven module
    ├── pom.xml
    ├── README.md
    └── src/
        ├── main/
        │   ├── java/com/cms/hospice/
        │   │   ├── HospicePricerApplication.java       # Spring Boot entry point
        │   │   ├── api/                                # HTTP boundary
        │   │   │   ├── HospicePricerController.java    # POST /api/v1/hospice/price
        │   │   │   ├── PricingRequest.java             # Inbound DTO (record, bean validation)
        │   │   │   └── PricingResponse.java            # Outbound DTO (record)
        │   │   ├── config/
        │   │   │   └── RateProvider.java               # Loads 27 fy*.yaml rate files at startup
        │   │   ├── data/                               # Reference data I/O
        │   │   │   ├── ReferenceDataLoader.java        # @PostConstruct orchestrator
        │   │   │   ├── CbsaFileParser.java             # Parses CBSA2021 flat file
        │   │   │   ├── MsaFileParser.java              # Parses MSAFILE flat file
        │   │   │   ├── ProviderFileParser.java         # Parses PROVFILE (240-byte records)
        │   │   │   ├── ProviderRepository.java         # In-memory, indexed by providerNumber
        │   │   │   └── WageIndexRepository.java        # In-memory CBSA + MSA indexes
        │   │   ├── model/                              # Immutable domain records
        │   │   │   ├── HospiceClaim.java               # Input (maps BILL-315-DATA)
        │   │   │   ├── PricingResult.java              # Output (pay amounts, RTC, day counts)
        │   │   │   ├── FiscalYearRates.java            # Rate constants for one FY period
        │   │   │   ├── ReturnCode.java                 # Enum: 00,73,74,75,77 / 10,20,30,40,50,51
        │   │   │   ├── ProviderData.java               # Provider master record
        │   │   │   ├── WageIndexEntry.java             # One CBSA/MSA wage index entry
        │   │   │   ├── RevenueLineItem.java            # Revenue code + units + DOS
        │   │   │   ├── RhcSplitResult.java             # HIGH/LOW days + payments (FY2016.1+)
        │   │   │   └── SiaResult.java                  # SIA per-day amounts (FY2016.1+)
        │   │   ├── pricing/                            # Calculation engine
        │   │   │   ├── FiscalYearStrategy.java         # Interface: calculate(claim, rates)
        │   │   │   ├── SimplePricerStrategy.java       # FY1998–FY2007 (CHC in hours, min 8h)
        │   │   │   ├── TransitionPricerStrategy.java   # FY2007.1–FY2012 (CHC in 15-min units)
        │   │   │   ├── ModernPricerStrategy.java       # FY2013–FY2016 (adds QIP FY2014+)
        │   │   │   ├── FullPricerStrategy.java         # FY2016.1–FY2021 (HIGH/LOW split + SIA)
        │   │   │   ├── PaymentCalculator.java          # Static: perDiem, chcHourly, chcFromQuarters
        │   │   │   ├── RhcSplitCalculator.java         # 60-day boundary: HIGH vs LOW RHC
        │   │   │   └── SiaCalculator.java              # EOL SIA per-day calculation
        │   │   └── service/                            # Orchestration layer
        │   │       ├── DriverService.java              # Top-level pricer (mirrors HOSDR210)
        │   │       ├── FiscalYearRouter.java           # NavigableMap routing to FY strategy
        │   │       └── ValidationService.java          # Validates enriched claim
        │   └── resources/
        │       ├── application.yaml                    # Port 8080, data file paths
        │       ├── data/
        │       │   ├── CBSA2021                        # ~7,478 CBSA wage index records
        │       │   ├── MSAFILE                         # Legacy MSA wage index
        │       │   └── PROVFILE                        # Provider master (240-byte records)
        │       └── rates/
        │           ├── fy1998.yaml … fy2021.yaml       # 27 rate files (FY1998–FY2021)
        │           └── fy2001a.yaml, fy2007_1.yaml, fy2016_1.yaml  # Mid-year updates
        └── test/
            ├── java/com/cms/hospice/
            │   ├── api/
            │   │   ├── AbstractRestAssuredIntegrationTest.java  # Base: SpringBootTest, RANDOM_PORT
            │   │   ├── HospicePricerControllerTest.java
            │   │   └── HospicePricerRestAssuredSmokeTest.java
            │   ├── config/
            │   │   └── RateProviderIntegrationTest.java
            │   ├── data/
            │   │   └── FileParserTest.java
            │   ├── pricing/
            │   │   ├── PaymentCalculatorTest.java
            │   │   ├── RhcSplitCalculatorTest.java
            │   │   ├── SiaCalculatorTest.java
            │   │   ├── StrategyTest.java
            │   │   └── TestFixtures.java               # Shared rate/claim builders
            │   ├── regression/
            │   │   ├── CobolParityRegressionTest.java  # Direct strategy, hardcoded rates
            │   │   ├── CobolRatefileRestAssuredParityTest.java  # HTTP + BILLFILE/RATEFILE fixtures
            │   │   ├── README.md
            │   │   └── support/
            │   │       ├── BillfileScenario.java
            │   │       ├── BillfileScenarioLoader.java
            │   │       ├── CobolFixturePaths.java      # Points to ../hospice-pricer-cobol/run/
            │   │       ├── CobolRecordSupport.java
            │   │       ├── RatefileExpectation.java
            │   │       └── RatefileExpectationParser.java
            │   └── service/
            │       ├── FiscalYearRouterTest.java
            │       └── ValidationServiceTest.java
            └── resources/
                └── data/
                    └── PROVFILE-TEST                   # Minimal provider fixture for tests
```

## Notable Paths
| Path | Purpose |
|---|---|
| `src/main/resources/rates/` | 27 YAML rate files; ALL required at startup |
| `src/main/resources/data/` | 3 flat reference files; all required at startup |
| `src/test/resources/data/PROVFILE-TEST` | Test-only provider file override |
