package com.mdtlabs.coreplatform.fhirmapper.common;

/**
 * <p>
 * To define the common static parameter used all over the application.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Feb 05, 2024
 */
public class Constants {

    // Fhir
    public static final String FHIR_BASE_URL = "urn:uuid:";
    public static final String BACK_SLASH = "/";
    public static final int ZERO = 0;
    public static final String FHIR_RESOURCE_RELEATEDPERSON = "RelatedPerson";
    public static final String FHIR_RESOURCE_GROUP = "Group";
    public static final String FHIR_RESOURCE_DEVICE = "Device";
    public static final String FHIR_DEVICE_TYPE = "phone";
    public static final String FHIR_RESOURCE_PATIENT = "Patient";
    public static final String FHIR_CODE_SYSTEM_V3_ROLE_CODE = "http://terminology.hl7.org/CodeSystem/v3-RoleCode";
    public static final String ATTRIBUTED_TO = "attributed-to";
    public static final String PRIMARILY_ATTRIBUTED_TO = "Patients primarily attributed to";
    public static final String EXAMPLE_SYSTEM_URL = "http://example.org";
    public static final String CLIENT = "client";
    public static final String RESPONSE = "response";
    public static final String STATUS = "status";
    public static final String LOCATION = "location";
    public static final String AUTHORIZATION = "Authorization";

    private Constants() {

    }

}