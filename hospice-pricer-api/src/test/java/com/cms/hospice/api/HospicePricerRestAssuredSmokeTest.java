package com.cms.hospice.api;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

class HospicePricerRestAssuredSmokeTest extends AbstractRestAssuredIntegrationTest {

    @Test
    void validClaim_rhcAllLow_returns200WithRtc73() {
        String request = """
                {
                  "providerNumber": "341234",
                  "npi": "1234567890",
                  "fromDate": "20210115",
                  "admissionDate": "20201001",
                  "providerCbsa": "16740",
                  "beneficiaryCbsa": "16740",
                  "priorBenefitDays": 0,
                  "priorBenefitDays2": 0,
                  "qipIndicator": " ",
                  "lineItems": [
                    {
                      "revenueCode": "0651",
                      "dateOfService": "20210115",
                      "units": 30
                    }
                  ]
                }
                """;

        PricingResponse response = given()
                .contentType("application/json")
                .body(request)
                .when()
                .post("/price")
                .then()
                .statusCode(200)
                .extract()
                .as(PricingResponse.class);

        assertThat(response.returnCode()).isEqualTo("73");
        assertThat(response.highRhcDays()).isEqualTo(0);
        assertThat(response.lowRhcDays()).isEqualTo(30);
        assertThat(response.payAmt1()).isGreaterThan(BigDecimal.ZERO);
        assertThat(response.payAmountTotal()).isGreaterThan(BigDecimal.ZERO);
    }
}