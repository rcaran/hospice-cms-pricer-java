package com.cms.hospice.regression.support;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class RatefileExpectationParser {

    public List<RatefileExpectation> load() {
        try {
            return Files.readAllLines(CobolFixturePaths.RATEFILE).stream()
                    .map(this::parseExpectation)
                    .toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load RATEFILE from " + CobolFixturePaths.RATEFILE, exception);
        }
    }

    private RatefileExpectation parseExpectation(String rawRecord) {
        String record = CobolRecordSupport.normalizeRecord(rawRecord);

        return new RatefileExpectation(
                CobolRecordSupport.trimmed(record, 308, 315),
                amount(record, 118),
                amount(record, 150),
                amount(record, 182),
                amount(record, 214),
                amount(record, 222),
                amount(record, 230),
                parseEolPayments(record),
                amount(record, 294),
                CobolRecordSupport.slice(record, 302, 303),
                CobolRecordSupport.parseInt(CobolRecordSupport.slice(record, 304, 305)),
                CobolRecordSupport.parseInt(CobolRecordSupport.slice(record, 306, 307)));
    }

    private List<BigDecimal> parseEolPayments(String record) {
        List<BigDecimal> values = new ArrayList<>(7);
        for (int index = 0; index < 7; index++) {
            values.add(amount(record, 238 + (index * 8)));
        }
        return values;
    }

    private BigDecimal amount(String record, int startInclusive1) {
        return CobolRecordSupport.parseAmount(CobolRecordSupport.slice(record, startInclusive1, startInclusive1 + 7));
    }
}