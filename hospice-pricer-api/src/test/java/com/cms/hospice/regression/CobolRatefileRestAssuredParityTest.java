package com.cms.hospice.regression;

import com.cms.hospice.api.AbstractRestAssuredIntegrationTest;
import com.cms.hospice.api.PricingRequest;
import com.cms.hospice.api.PricingResponse;
import com.cms.hospice.regression.support.BillfileScenario;
import com.cms.hospice.regression.support.BillfileScenarioLoader;
import com.cms.hospice.regression.support.RatefileExpectation;
import com.cms.hospice.regression.support.RatefileExpectationParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class CobolRatefileRestAssuredParityTest extends AbstractRestAssuredIntegrationTest {

    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    static Stream<Arguments> parityCases() {
        List<BillfileScenario> scenarios = new BillfileScenarioLoader().load();
        Map<String, RatefileExpectation> expectations = new RatefileExpectationParser().load().stream()
                .collect(java.util.stream.Collectors.toMap(RatefileExpectation::caseId, Function.identity()));

        return scenarios.stream().map(scenario -> Arguments.of(
                scenario.caseId(),
                scenario.request(),
                expectations.get(scenario.caseId())));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("parityCases")
    void price_matchesCobolRatefile(String caseId, PricingRequest request, RatefileExpectation expected) {
        assertThat(expected)
                .as("Missing RATEFILE expectation for %s", caseId)
                .isNotNull();

        PricingResponse response = given()
                .contentType("application/json")
                .body(toJson(request))
                .when()
                .post("/price")
                .then()
                .statusCode(200)
                .extract()
                .as(PricingResponse.class);

        assertThat(response.returnCode())
                .as("RTC mismatch for %s", caseId)
                .isEqualTo(expected.returnCode());
        assertAmount(response.payAmountTotal(), expected.payAmountTotal(), caseId, "payAmountTotal");
        assertAmount(response.payAmt1(), expected.payAmt1(), caseId, "payAmt1");
        assertAmount(response.payAmt2(), expected.payAmt2(), caseId, "payAmt2");
        assertAmount(response.payAmt3(), expected.payAmt3(), caseId, "payAmt3");
        assertAmount(response.payAmt4(), expected.payAmt4(), caseId, "payAmt4");
        assertAmount(response.naAddOnPay1(), expected.naAddOnPay1(), caseId, "naAddOnPay1");
        assertAmount(response.naAddOnPay2(), expected.naAddOnPay2(), caseId, "naAddOnPay2");
        assertThat(response.highRhcDays())
                .as("highRhcDays mismatch for %s", caseId)
                .isEqualTo(expected.highRhcDays());
        assertThat(response.lowRhcDays())
                .as("lowRhcDays mismatch for %s", caseId)
                .isEqualTo(expected.lowRhcDays());

        for (int index = 0; index < expected.eolAddOnDayPayments().size(); index++) {
            assertAmount(eolPaymentAt(response.eolAddOnDayPayments(), index), expected.eolAddOnDayPayments().get(index),
                    caseId, "eolAddOnDayPayments[" + index + "]");
        }
    }

    private void assertAmount(BigDecimal actual, BigDecimal expected, String caseId, String fieldName) {
        assertThat(normalizeAmount(actual))
                .as("%s mismatch for %s", fieldName, caseId)
                .isCloseTo(expected, within(TOLERANCE));
    }

    private BigDecimal eolPaymentAt(List<BigDecimal> payments, int index) {
        if (payments == null || index >= payments.size()) {
            return BigDecimal.ZERO;
        }
        return Objects.requireNonNullElse(payments.get(index), BigDecimal.ZERO);
    }

    private BigDecimal normalizeAmount(BigDecimal amount) {
        return Objects.requireNonNullElse(amount, BigDecimal.ZERO);
    }
}