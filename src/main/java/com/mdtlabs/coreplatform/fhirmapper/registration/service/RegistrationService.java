package com.mdtlabs.coreplatform.fhirmapper.registration.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientValidationResponseDTO;

/**
 * <p>
 * This interface is a service to perform operation on Registration.
 * </p>
 *
 * @author Karthick M created on Aug 05, 2024
 */
public interface RegistrationService {

    /**
     * Register a Patient and member.
     * 
     * @param request
     * @return EnrollmentResponseDTO
     */
    EnrollmentResponseDTO registerPatientAndMember(EnrollmentRequestDTO request);

    /**
     * Validates Patient from national-id.
     * 
     * @param request
     * @return PatientValidationResponseDTO
     */
    PatientValidationResponseDTO isPatientPresentInRelatedPerson(BioDataDTO request);
    
}
