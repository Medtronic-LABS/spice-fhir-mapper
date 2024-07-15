package com.mdtlabs.coreplatform.fhirmapper.patient.controller;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

import org.hl7.fhir.r4.model.Bundle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * This class is a controller class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nanthinee sugumar created on Feb 28, 2024
 */
@RestController
@RequestMapping(value = "/patient")
@Validated
public class PatientController {
    @Autowired
    private PatientService patientService;

    /**
     * Creates a Patient resource in a FHIR Bundle by using patient id.
     *
     * @param request The RequestDTO object containing the Patient data.
     * @return The ID of the created Patient resource.
     */
    @PostMapping("/create")
    public String createPatientByPatientId(@RequestBody RequestDTO request) {
        return patientService.createPatientByPatientId(request);
    }

    /**
     * Get a patientRequestDTO form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return patientRequestDTO Entity
     */
    @PostMapping("/list")
    public Map<String, Object> getPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        return patientService.getPatientList(patientRequestDTO);
    }

    /**
     * Get a patientDTO form FHIR DB.
     *
     * @param requestDTO - patientDTO dto
     * @return patientDTO Entity
     */
    @PostMapping("/patientDetails")
    public PatientDetailsDTO getPatientDetails(@RequestBody RequestDTO requestDTO) {
        return patientService.getPatientDetails(requestDTO);
    }

    /**
     * search a patientRequestDTO form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return success response of patientDTO Entity
     */
    @PostMapping("/search")
    public Map<String, Object> searchPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        return Objects.isNull(patientRequestDTO.getFilter()) ? patientService.searchPatient(patientRequestDTO) :
                patientService.getPatientList(patientRequestDTO);
    }

    /**
     * Get Patient Status by PatientId
     * @param requestDTO patient Id
     * @return List of Patient Status
     */
    @PostMapping("/patient-status")
    public Map<String, Object> getPatientStatus(@RequestBody RequestDTO requestDTO) {
        requestDTO.setTicketType(Constants.ICCM);
        return patientService.getPatientStatus(requestDTO);
    }

    /**
     * Update Patient Status by PatientId
     * @param requestDTO patient id and Details
     * @return FHIR response object
     */
    @PostMapping("/update-patient-status")
    public ResponseEntity<FhirResponseDTO> updatePatientStatus(@RequestBody RequestDTO requestDTO) {
         return patientService.updateStatusOfServiceRequest(requestDTO);
    }

    /**
     * Create Patient Referral Ticket by PatientId
     *
     * @param referralTicketDTO patient Id
     * @return List of Tickets
     */
    @PostMapping("/referral-tickets/create")
    public ReferralDetailsDTO createReferralTicket(@RequestBody ReferralDetailsDTO referralTicketDTO) {
        return patientService.createReferralTicketForMedicalReview(referralTicketDTO,
                new Bundle().setType(Bundle.BundleType.TRANSACTION), Boolean.TRUE, Boolean.FALSE);
    }

    /**
     * Get Patient Referral Ticket by PatientId
     * @param requestDTO patient Id
     * @return List of Tickets
     */
    @PostMapping("/referral-tickets")
    public List<ReferralTicketDTO> getReferralTicket(@RequestBody RequestDTO requestDTO) {
        return patientService.getReferralTicketes(requestDTO.getPatientId(), requestDTO.getTicketId(),
                requestDTO.getType(), requestDTO.getTicketType());
    }
    
    /**
     * Creates patient Diagnosis.
     * 
     * @param diagnosis
     * @return
     */
    @PostMapping("/confirm-diagnosis")
    public void updatePatientDiagnosis(@RequestBody DiagnosisDTO diagnosis) {
        patientService.createDiagnosis(diagnosis);
    }

    /**
     * Gets patient Diagnosis.
     * 
     * @param request
     * @return
     */
    @PostMapping("/diagnosis-details")
    public List<DiseaseDTO> getPatientDiagnosis(@RequestBody RequestDTO request) {
        return patientService.getPatientDiagnosis(request, Boolean.FALSE, Boolean.TRUE);
    }

    /**
     * Get patient pregnancy information by villages
     *
     * @param request - RequestDTO Entity
     * @return PregnancyInfo list
     */
    @PostMapping("/pregnancy/info")
    public List<PregnancyInfo> getPregnancyInfoByVillages(@RequestBody RequestDTO request) {
        return patientService.getPregnancyInfoByVillages(request);
    }

    /**
     * Update referral ticket by member id
     *
     * @param request - RequestDTO Entity
     */
    @PostMapping("/referral-tickets/update")
    public void updateReferralTicketByMemberId(@RequestBody RequestDTO request) {
        patientService.updateReferralTicketByMemberId(request, null);
    }


}
