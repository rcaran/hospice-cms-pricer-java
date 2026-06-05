package com.cms.hospice.regression.support;

import java.math.BigDecimal;
import java.util.List;

public record RatefileExpectation(
        String caseId,
        BigDecimal payAmt1,
        BigDecimal payAmt2,
        BigDecimal payAmt3,
        BigDecimal payAmt4,
        BigDecimal naAddOnPay1,
        BigDecimal naAddOnPay2,
        List<BigDecimal> eolAddOnDayPayments,
        BigDecimal payAmountTotal,
        String returnCode,
        int highRhcDays,
        int lowRhcDays) {
}