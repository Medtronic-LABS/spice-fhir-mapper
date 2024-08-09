package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;

/**
 * This is a DTO class for storing Performance Monitoring request data.
 *
 * @author Nandhakumar created on July 22, 2024.
 */
@Data
public class PerformanceReport {

    private String villageId;

    private String villageName;

    private String chwName;

    private int household;

    private int iccm;

    private int otherSymptoms;

    private int rmnch;

    private int householdMember;

    private int referred;

    private int recovered;

    private int onTreatment;

    private int worsened;

    public void setHousehold() {
        this.household++;
    }

    public void setEncounterType(String encounterType) {
        if (Constants.ICCM.equals(encounterType)) {
            this.iccm++;
        } else if (Constants.OTHER_SYMPTOMS.equals(encounterType)) {
            this.otherSymptoms++;
        } else if (Constants.RMNCH_ASSESSMENTS.contains(encounterType)) {
            this.rmnch++;
        }
    }

    public void setTicketStatus(String status) {
        if (Constants.REFERRED.equals(status)) {
            this.referred++;
        } else if (Constants.ON_TREATMENT.equals(status)) {
            this.onTreatment++;
        } else if (Constants.RECOVERED.equals(status)) {
            this.recovered++;
        } else if (Constants.WORSENED.equals(status)) {
            this.worsened++;
        }
    }

    public void setHouseholdMember() {
        this.householdMember++;
    }

    public void setReferred() {
        this.referred++;
    }

    public void setRecovered() {
        this.recovered++;
    }

    public void setOnTreatment() {
        this.onTreatment++;
    }

    public void setWorsened() {
        this.worsened++;
    }
}
