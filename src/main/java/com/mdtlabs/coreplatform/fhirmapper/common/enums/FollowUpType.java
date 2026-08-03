package com.mdtlabs.coreplatform.fhirmapper.common.enums;

import org.apache.commons.lang3.StringUtils;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;

/**
 * Nurse follow-up list categories. Tele Support types (OVERDUE, MISSED_VISIT, LTF) are
 * calculated dynamically from {@code lastReviewDate}, once {@code nextMedicalReviewDate}
 * has been missed.
 */
public enum FollowUpType {

    SCREENED(FhirConstants.SCREENED),
    REFERRED(Constants.REFERRED),
    OVERDUE(Constants.OVERDUE),
    MISSED_VISIT(Constants.MISSED_VISIT),
    LTF(Constants.LTF);

    private final String value;

    FollowUpType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static FollowUpType from(String followUpType) {
        if (StringUtils.isBlank(followUpType)) {
            return null;
        }
        for (FollowUpType type : values()) {
            if (type.value.equalsIgnoreCase(followUpType)) {
                return type;
            }
        }
        return null;
    }

    public boolean isTeleSupport() {
        return this == OVERDUE || this == MISSED_VISIT || this == LTF;
    }

    public boolean isServiceRequestBased() {
        return this == SCREENED || this == REFERRED;
    }

    public boolean requiresPostFetchTotalCount() {
        return this == SCREENED || this == REFERRED || isTeleSupport();
    }

    /**
     * @param overdueDays complete calendar days since {@code lastReviewDate}
     */
    public boolean matchesTeleSupportEligibility(long overdueDays) {
        return switch (this) {
            case OVERDUE -> overdueDays >= Constants.TELE_SUPPORT_OVERDUE_MIN_DAYS
                    && overdueDays <= Constants.TELE_SUPPORT_OVERDUE_MAX_DAYS;
            case MISSED_VISIT -> overdueDays >= Constants.TELE_SUPPORT_MISSED_VISIT_MIN_DAYS
                    && overdueDays <= Constants.TELE_SUPPORT_MISSED_VISIT_MAX_DAYS;
            case LTF -> overdueDays > Constants.TELE_SUPPORT_MISSED_VISIT_MAX_DAYS;
            default -> false;
        };
    }
}
