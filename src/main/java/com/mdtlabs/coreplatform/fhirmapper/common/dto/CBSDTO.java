package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * <p>
 * This is a DTO class for CBS Details.
 * <p>
 *
 * @author Denisha.J Created on Feb 13, 2025.
 */

@Data
public class CBSDTO {

    private List<String> notifiableConditions;

    private String birth;

    private String otherNotifiableConditions;

    private Boolean deathOfMother;

    private Date dateOfDelivery;

}
