package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for family planning information.
 * </p>
 *
 * @author Ragul Venkatesan Created on May 12, 2025.
 */
@Data
public class FamilyPlanningContraceptiveDTO {

    private String id;

    private String clinicalNotes;

    private String patientId;

    private String assessmentName;

    private EncounterDetailsDTO encounter;

    private Contraceptive contraceptive;

    private String patientStatus;

    private List<Map<String, String>> summaryStatus;

    @Data
    public static class Contraceptive {
        private String occupation;
        private String maritalStatus;
        private String clientType;
        private String postPartum;
        private String combinedOralContraceptive;
        private String otherCombinedOralContraceptive;
        private String progestinOnlyOrals;
        private String otherProgestinOnlyOrals;
        private Integer microlutQuantity;
        private String injectables;
        private String otherInjectables;
        private List<String> iucd;
        private String implants;
        private String otherImplants;
        private String condoms;
        private String emergencyContraceptive;
        private String permanentMethod;
        private String otherPermanentMethod;
    }

    public FamilyPlanningContraceptiveDTO() {

    }

    public FamilyPlanningContraceptiveDTO(String id) {
        this.id = id;
    }
}
