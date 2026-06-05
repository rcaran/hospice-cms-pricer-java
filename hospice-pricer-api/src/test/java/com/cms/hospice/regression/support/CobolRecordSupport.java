package com.cms.hospice.regression.support;

import java.math.BigDecimal;

final class CobolRecordSupport {

    private static final int RECORD_LENGTH = 315;

    private CobolRecordSupport() {
    }

    static String normalizeRecord(String rawRecord) {
        if (rawRecord.length() >= RECORD_LENGTH) {
            return rawRecord;
        }
        return rawRecord + " ".repeat(RECORD_LENGTH - rawRecord.length());
    }

    static String slice(String record, int startInclusive1, int endInclusive1) {
        String normalized = normalizeRecord(record);
        return normalized.substring(startInclusive1 - 1, endInclusive1);
    }

    static String trimmed(String record, int startInclusive1, int endInclusive1) {
        return slice(record, startInclusive1, endInclusive1).trim();
    }

    static int parseInt(String rawValue) {
        String digits = rawValue.trim();
        if (digits.isEmpty()) {
            return 0;
        }
        return Integer.parseInt(digits);
    }

    static BigDecimal parseAmount(String rawValue) {
        String digits = rawValue.trim();
        if (digits.isEmpty()) {
            return BigDecimal.ZERO.setScale(2);
        }
        return new BigDecimal(digits).movePointLeft(2);
    }
}