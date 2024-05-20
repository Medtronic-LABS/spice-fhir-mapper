package com.mdtlabs.coreplatform.fhirmapper.patient.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo;
import org.hl7.fhir.r4.model.Bundle;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;


public interface PatientService {


    /**
     * To get patient details
     *
     * @param patientRequestDTO A PatientDTO objects.
     * @return The method is returning a PatientRequestDTO object.
     */
    Map<String, Object> getPatientList(PatientRequestDTO patientRequestDTO);

    /**
     * To search patient details
     *
     * @param patientRequestDTO A PatientRequestDTO objects.
     * @return The method is returning a List of PatientDTO object.
    */
    Map<String, Object> searchPatient(PatientRequestDTO patientRequestDTO);

    /**
     * To get patient details
     *
     * @param requestDTO A PatientDTO objects.
     * @return The method is returning a PatientDTO object.
     */
    PatientDetailsDTO getPatientDetails(RequestDTO requestDTO);

    /**
     * Get Patient status by PatientId
     * @param requestDTO patient Id
     * @return List of Status
     */
    public Map<String, Object> getPatientStatus(RequestDTO requestDTO);

    /**
     * Update Patient Status by PatientId
     * @param requestDTO patient id and Details
     * @return FHIR response object
     */
    public ResponseEntity<FhirResponseDTO> updateStatusOfServiceRequest(RequestDTO requestDTO);

    /**
     * Create new Patient FHIR
     *
     * @param patientId member Details
     * @param bundle Bundle Object
     *
     * @return Patient reference
     */
    public Map<String, String> createPatient(String patientId, Bundle bundle, ProvenanceDTO provenanceDTO);

    /**
     * Get Patient Referral Ticket by PatientId
     * @param patientId patient Id
     * @param serviceRequestId service Request Id
     * @param type type of the Ticket
     * @return List of Tickets
     */
    public List<ReferralTicketDTO> getReferralTicketes(String patientId, String serviceRequestId, String type,
                                                       String assessmentType);

    /**
     * Create Patient Referral Ticket by PatientId
     *
     * @param referralTicketDTO patient Id
     * @return List of Tickets
     */
    public ReferralDetailsDTO createReferralTicket(ReferralDetailsDTO referralTicketDTO, Bundle bundle,
                                                   boolean createRecord);

    /**
     * Creates patient diagnosis.
     * 
     * @param diagnosis
     */
    void createDiagnosis(DiagnosisDTO diagnosis);

    /**
     * Gets a patient diagnosis.
     * 
     * @param request
     * @return
     */
    List<DiseaseDTO> getPatientDiagnosis(RequestDTO request);

    /**
     * Get patient pregnancy information by villages
     *
     * @param request - RequestDTO Entity
     * @return PregnancyInfo list
     */
    List<PregnancyInfo> getPregnancyInfoByVillages(RequestDTO request);

    /**
     * Update referral ticket by assessment id
     *
     * @param request - RequestDTO Entity
     */
    void updateReferralTicketByAssessmentId(RequestDTO request);

}
