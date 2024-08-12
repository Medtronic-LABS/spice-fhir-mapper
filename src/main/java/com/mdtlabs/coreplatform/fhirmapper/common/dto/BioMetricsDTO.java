package com.mdtlabs.coreplatform.fhirmapper.common.dto;

<<<<<<< HEAD
import java.util.Calendar;
import java.util.Date;
import java.util.Objects;

import lombok.Data;

/**
 * This DTO class for Bio metrics details.
 *
 * @author Gokul A created on Aug 12, 2024
 */
@Data
public class BioMetricsDTO {

    private String gender;

    private Integer age;

    private Date dateOfBirth;

    private Double height;

    private Double weight;

    private Double bmi;
    private String bmiCategory;

    private Boolean isRegularSmoker;

    private Boolean isPregnant;

    private Boolean isphysicallyActive;

    private boolean isFamilyDiabetesHistory;

    private boolean isBeforeGestationalDiabetes;

    public Date getDateOfBirth() {
        if (Objects.isNull(this.dateOfBirth)) {
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.YEAR, -age);
            return calendar.getTime();
        }
        return this.dateOfBirth;
    }

}
