package com.cms.hospice.regression.support;

import com.cms.hospice.api.PricingRequest;

public record BillfileScenario(String caseId, PricingRequest request) {
}