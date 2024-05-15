package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class MedicalReviewPregnancySummaryDetailsDTO {

    private String id;

    private List<String> presentingComplaints;

    private String presentingComplaintsNotes;

    private List<String> obstetricExaminations;

    private String obstetricExaminationNotes;
    
    private Long visitNumber;

    private String clinicalNotes;

    private Double bmi;

    private Double fundalHeight;

    private Double fetalHeartRate;

    private Date dateOfReview;
}


