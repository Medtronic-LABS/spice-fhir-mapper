package com.mdtlabs.coreplatform.fhirmapper.patientvisit.service;

import java.util.Map;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientVisitDTO;

/**
 * <p>
 * This class is a service class to perform operation on Patient visit.
 * </p>
 *
 * @author Karthick M created on Aug 19, 2024
 */
public interface PatientVisitService {

    /**
     * Creats a patient visit with encounter resource.
     * 
     * @param patientVisit
     * @return Map<String, String>
     */
    Map<String, String> createPatientVisit(PatientVisitDTO patientVisit);
    
}
