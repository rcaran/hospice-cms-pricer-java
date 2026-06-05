package com.cms.hospice.regression.support;

import com.cms.hospice.api.PricingRequest;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class BillfileScenarioLoader {

    public List<BillfileScenario> load() {
        try {
            return Files.readAllLines(CobolFixturePaths.BILLFILE).stream()
                    .map(this::parseScenario)
                    .toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load BILLFILE from " + CobolFixturePaths.BILLFILE, exception);
        }
    }

    private BillfileScenario parseScenario(String rawRecord) {
        String record = CobolRecordSupport.normalizeRecord(rawRecord);
        String caseId = CobolRecordSupport.trimmed(record, 308, 315);
        List<PricingRequest.LineItemRequest> lineItems = parseLineItems(record);

        PricingRequest request = new PricingRequest(
                CobolRecordSupport.trimmed(record, 11, 16),
                CobolRecordSupport.slice(record, 1, 10),
                CobolRecordSupport.slice(record, 17, 24),
                CobolRecordSupport.trimmed(record, 25, 32),
                CobolRecordSupport.trimmed(record, 43, 47),
                CobolRecordSupport.trimmed(record, 48, 52),
                CobolRecordSupport.parseInt(CobolRecordSupport.slice(record, 65, 66)),
                CobolRecordSupport.parseInt(CobolRecordSupport.slice(record, 67, 68)),
                parseEolUnits(record),
                parseQipIndicator(record),
                lineItems);

        return new BillfileScenario(caseId, request);
    }

    private List<Integer> parseEolUnits(String record) {
        List<Integer> eolUnits = new ArrayList<>(7);
        for (int day = 0; day < 7; day++) {
            int start = 69 + (day * 2);
            eolUnits.add(CobolRecordSupport.parseInt(CobolRecordSupport.slice(record, start, start + 1)));
        }
        return eolUnits;
    }

    private String parseQipIndicator(String record) {
        String qip = CobolRecordSupport.slice(record, 93, 93);
        return qip.isBlank() ? " " : qip;
    }

    private List<PricingRequest.LineItemRequest> parseLineItems(String record) {
        List<PricingRequest.LineItemRequest> lineItems = new ArrayList<>(4);
        for (int slot = 0; slot < 4; slot++) {
            int groupStart = 94 + (slot * 32);
            String revenueCode = CobolRecordSupport.trimmed(record, groupStart, groupStart + 3);
            if (revenueCode.isEmpty()) {
                continue;
            }

            String hcpc = CobolRecordSupport.trimmed(record, groupStart + 4, groupStart + 8);
            String dateOfService = CobolRecordSupport.trimmed(record, groupStart + 9, groupStart + 16);
            int units = CobolRecordSupport.parseInt(CobolRecordSupport.slice(record, groupStart + 17, groupStart + 23));

            lineItems.add(new PricingRequest.LineItemRequest(
                    slot + 1,
                    revenueCode,
                    hcpc.isEmpty() ? null : hcpc,
                    dateOfService.isEmpty() ? null : dateOfService,
                    units));
        }
        return lineItems;
    }
}