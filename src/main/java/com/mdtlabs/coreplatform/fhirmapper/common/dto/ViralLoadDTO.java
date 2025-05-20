package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;

import lombok.Data;

@Data
public class ViralLoadDTO {

    private Date collectionDate;

    private String gestationAtCollection;

    private String result;
}
