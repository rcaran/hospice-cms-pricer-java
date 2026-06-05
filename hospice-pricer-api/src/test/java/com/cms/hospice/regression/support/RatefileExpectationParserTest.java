package com.cms.hospice.regression.support;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

class RatefileExpectationParserTest {

    private final RatefileExpectationParser parser = new RatefileExpectationParser();

    @Test
    void load_readsAll45CobolResults() {
        var expectations = parser.load();

        assertThat(expectations).hasSize(45);
        assertThat(expectations).extracting(RatefileExpectation::caseId).doesNotHaveDuplicates();
    }

    @Test
    void load_parsesKnownGoldenValues() {
        Map<String, RatefileExpectation> byCaseId = parser.load().stream()
                .collect(java.util.stream.Collectors.toMap(RatefileExpectation::caseId, Function.identity()));

        RatefileExpectation tc01 = byCaseId.get("TC01");
        assertThat(tc01.payAmt1()).isEqualByComparingTo(new BigDecimal("4509.47"));
        assertThat(tc01.payAmountTotal()).isEqualByComparingTo(new BigDecimal("4509.47"));
        assertThat(tc01.returnCode()).isEqualTo("73");
        assertThat(tc01.highRhcDays()).isZero();
        assertThat(tc01.lowRhcDays()).isEqualTo(30);

        RatefileExpectation tc23 = byCaseId.get("TC23-MLT");
        assertThat(tc23.payAmountTotal()).isEqualByComparingTo(new BigDecimal("10305.68"));
        assertThat(tc23.returnCode()).isEqualTo("73");

        RatefileExpectation tc41 = byCaseId.get("TC41-10C");
        assertThat(tc41.payAmt2()).isEqualByComparingTo(new BigDecimal("350.60"));
        assertThat(tc41.payAmountTotal()).isEqualByComparingTo(new BigDecimal("350.60"));
        assertThat(tc41.returnCode()).isEqualTo("00");
    }
}