package com.cms.hospice.regression.support;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

class BillfileScenarioLoaderTest {

    private final BillfileScenarioLoader loader = new BillfileScenarioLoader();

    @Test
    void load_returnsAll45CobolCasesWithDistinctIds() {
        var scenarios = loader.load();

        assertThat(scenarios).hasSize(45);
        assertThat(scenarios).extracting(BillfileScenario::caseId).doesNotHaveDuplicates();
    }

    @Test
    void load_preservesSlotsAndClaimDataFromBillfile() {
        Map<String, BillfileScenario> byCaseId = loader.load().stream()
                .collect(java.util.stream.Collectors.toMap(BillfileScenario::caseId, Function.identity()));

        BillfileScenario tc01 = byCaseId.get("TC01");
        assertThat(tc01.request().providerNumber()).isEqualTo("341234");
        assertThat(tc01.request().npi()).isEqualTo("1234567890");
        assertThat(tc01.request().lineItems()).hasSize(1);
        assertThat(tc01.request().lineItems().getFirst().slot()).isEqualTo(1);
        assertThat(tc01.request().lineItems().getFirst().revenueCode()).isEqualTo("0651");
        assertThat(tc01.request().lineItems().getFirst().units()).isEqualTo(30);

        BillfileScenario tc23 = byCaseId.get("TC23-MLT");
        assertThat(tc23.request().lineItems()).hasSize(4);
        assertThat(tc23.request().lineItems()).extracting(item -> item.slot()).containsExactly(1, 2, 3, 4);

        BillfileScenario tc37 = byCaseId.get("TC37-10Z");
        assertThat(tc37.request().lineItems()).hasSize(1);
        assertThat(tc37.request().lineItems().getFirst().slot()).isEqualTo(2);
        assertThat(tc37.request().lineItems().getFirst().revenueCode()).isEqualTo("0652");
    }
}