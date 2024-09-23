package com.mdtlabs.coreplatform.fhirmapper.prescription.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.prescription.service.PrescriptionRequestService;

/**
 * Implementation of the MedicationRequestService implementation.
 * This class provides methods to handle medical request-related operations.
 *
 * @author Yogeshwaran Mohan created on Apr 17, 2024
 */
@Service
public class PrescriptionRequestServiceImpl implements PrescriptionRequestService {

    @Autowired
    PatientService patientService;

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private RestApiUtil restApiUtil;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Autowired
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    private FhirMapper fhirMapper;

    /**
     * Adds list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param prescriptionToSave The list of prescription review DTO containing the data for adding medication-request reference.
     * @param patientReference   patient_res_id from fhir
     * @param encounterDetails   encounter details
     * @param bundle             bundle object
     */

    public void createMedicationRequest(List<PrescriptionDTO> prescriptionToSave, String patientReference,
                                        EncounterDetailsDTO encounterDetails, Bundle bundle) {
        String signatureRef = fhirAssessmentMapper.createObservation(encounterDetails, Constants.SIGNATURE,
                Constants.PRESCRIPTION, encounterDetails.getSignature(), bundle);
        prescriptionToSave.forEach(prescriptionRequest -> {
            MedicationRequest medicationRequest = new MedicationRequest();
            medicationRequest.setSubject(new Reference(patientReference));
            String uuid = fhirUtils.getUniqueId();
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL, uuid);
            medicationRequest.setEncounter(new Reference(encounterDetails.getId()));
            medicationRequest = fhirAssessmentMapper.mapMedicationRequest(prescriptionRequest, medicationRequest);
            medicationRequest.setSupportingInformation(List.of(new Reference(signatureRef)));
            fhirUtils.setBundle(url, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                    Bundle.HTTPVerb.POST, medicationRequest, bundle, encounterDetails.getProvenance());
        });
    }

    /**
     * returns list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param requestDTO The request review DTO containing the data for adding medication-request reference.
     * @return List<PrescriptionRequestDTO> which is the result of the operation.
     */
    @Override
    public List<PrescriptionDTO> getPrescriptions(RequestDTO requestDTO) {
        Bundle prescriptionBundle = getPrescriptionBundle(requestDTO);
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        prescriptionBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                prescriptionDTOList.add(prescriptionDTO);
            }
        });
        return prescriptionDTOList;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PrescriptionDTO> listFillPrescriptions(RequestDTO requestDTO) {
        Bundle prescriptionBundle = getPrescriptionBundle(requestDTO);
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        prescriptionBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof MedicationRequest medicationRequest
                    && !medicationRequest.getDosageInstruction().isEmpty()
                    && Objects.nonNull(medicationRequest.getDosageInstructionFirstRep().getTiming())
                    && ( medicationRequest.getDosageInstructionFirstRep().getTiming()
                    .getRepeat().getPeriod().longValue() > Constants.ZERO_LONG)) {
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                prescriptionDTOList.add(prescriptionDTO);
            }
        });
        return prescriptionDTOList;
    }

    /**
     * Create or Updates a medicationRequest resource
     * This method constructs resource based on prescription
     *
     * @param prescriptionRequestDTO The prescription review DTO containing the data for adding medication-request reference.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @Override
    public Map<String, String> createOrUpdateMedicationRequest(PrescriptionRequestDTO prescriptionRequestDTO) {
        List<PrescriptionDTO> prescriptionToSave = new ArrayList<>();
        Map<String, PrescriptionDTO> prescriptionToUpdate = new HashMap<>();
        List<PrescriptionDTO> prescriptions = Objects.nonNull(prescriptionRequestDTO.getPrescriptions()) ?
                prescriptionRequestDTO.getPrescriptions() : new ArrayList<>();
        if (prescriptions.isEmpty()) {
            throw new DataNotAcceptableException(1011);
        }
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        patientService.setPatientReferenceInEncounterDetails(prescriptionRequestDTO.getEncounter(), bundle);
        prescriptionRequestDTO.getEncounter().setSignature(prescriptionRequestDTO.getSignature());
        prescriptions.forEach(prescriptionDTO -> {
            if (Objects.isNull(prescriptionDTO.getPrescriptionId())) {
                prescriptionToSave.add(prescriptionDTO);
            } else {
                prescriptionToUpdate.put(prescriptionDTO.getPrescriptionId(), prescriptionDTO);
            }
        });
        createEncounter(prescriptionRequestDTO.getEncounter(), bundle);
        if (!prescriptionToSave.isEmpty()) {
            createMedicationRequest(prescriptionToSave, prescriptionRequestDTO.getEncounter().getPatientReference(), prescriptionRequestDTO.getEncounter(), bundle);
        }
        if (!prescriptionToUpdate.isEmpty()) {
            updateMedicationRequest(prescriptionToUpdate, prescriptionRequestDTO.getEncounter().getPatientReference(), prescriptionRequestDTO.getEncounter(), bundle);
        }
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, String> response = new HashMap<>();
        Map<String, List<String>> fhirResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.put(Constants.KEY_ENCOUNTER_ID, !Objects.isNull(fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER))
                && !fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER).isEmpty()
                ? fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER).getFirst() :
                fhirUtils.getIdFromReference(prescriptionRequestDTO.getEncounter().getId()));
        response.put(Constants.KEY_PATIENT_REFERENCE, !Objects.isNull(fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT)) &&
                !fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).isEmpty() ?
                fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).getFirst() :
                fhirUtils.getIdFromReference(prescriptionRequestDTO.getEncounter().getPatientReference()));
        return response;
    }


    /**
     * Creates an Encounter.
     *
     * @param encounterDetails Encounter Details dto
     * @param bundle           bundle object
     */
    private void createEncounter(EncounterDetailsDTO encounterDetails, Bundle bundle) {
        encounterDetails.setPrescribed(Boolean.TRUE);
        if (StringUtils.isEmpty(encounterDetails.getId())) {
            encounterDetails.setStartTime(new Date());
            encounterDetails.setEndTime(new Date());
            encounterDetails.setId(fhirAssessmentMapper.createEncounter(encounterDetails, bundle, null, encounterDetails.getPatientVisitId()));
        } else {
            encounterDetails.setStartTime(null);
            encounterDetails.setEndTime(new Date());
            fhirAssessmentMapper.updateEncounter(encounterDetails, bundle, null, encounterDetails.getPatientVisitId());
            encounterDetails.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.FORWARD_SLASH, encounterDetails.getId()));
        }
    }

    /**
     * Adds list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param prescriptionToUpdate The list of prescription review DTO containing the data for adding medication-request reference.
     * @param patientReference     patient_res_id from fhir
     * @param encounterDetails     encounter details
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */

    private void updateMedicationRequest(Map<String, PrescriptionDTO> prescriptionToUpdate, String patientReference, EncounterDetailsDTO encounterDetails, Bundle bundle) {
        Bundle bundleRequest = getMedicationRequestById(prescriptionToUpdate.keySet());
        bundleRequest.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionDTO prescription = prescriptionToUpdate.get(medicationRequest.getIdPart());
                medicationRequest.setSubject(new Reference(patientReference));
                medicationRequest.setEncounter(new Reference(encounterDetails.getId()));
                medicationRequest = fhirAssessmentMapper.mapMedicationRequest(prescription, medicationRequest);
                fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.FORWARD_SLASH, medicationRequest.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, medicationRequest.getIdPart()),
                        Bundle.HTTPVerb.PUT, medicationRequest, bundle, encounterDetails.getProvenance());
            }
        });
    }

    /**
     * returns bundle of  medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param requestDTO The prescription review DTO containing the data for adding medication-request reference.
     * @return Bundle which is the result of the operation.
     */
    private Bundle getPrescriptionBundle(RequestDTO requestDTO) {
        String url = String.format(Constants.PRESCRIPTION_LIST_PARAMS, requestDTO.getPatientReference(),
                Boolean.FALSE.equals(requestDTO.getIsActive()) ? Constants.COMPLETED_SMALLER_CASE : Constants.ACTIVE);
        return restApiUtil.getBatchRequest(url);
    }


    /**
     * Get Patient by Identifier without offset
     *
     * @param prescriptionResIds
     * @return Bundle
     */
    private Bundle getMedicationRequestById(Set<String> prescriptionResIds) {
        String url = String.format(Constants.GET_PRESCRIPTION_PARAMS, String.join(Constants.COMMA, prescriptionResIds));
        return restApiUtil.getBatchRequest(url);
    }

    /**
     * Get encounter history of patient.
     *
     * @param request
     * @return List<Map < String, Object>>
     */
    private List<Map<String, Object>> getEncounterHistory(RequestDTO request) {
        List<Map<String, Object>> encounterList = new ArrayList<>();
        String url = String.format(Constants.GET_PRESCRIPTION_ENCOUNTER_QUERY, request.getPatientReference(),
                StringUtil.concatString(FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL, Constants.VERTICAL_BAR, Constants.PRESCRIBED));
        Bundle bundle = restApiUtil.getBatchRequest(url);
        bundle.getEntry().stream().forEach(resource -> {
            Encounter encounter = (Encounter) resource.getResource();
            encounterList.add(Map.of(Constants.ID, encounter.getIdPart(), Constants.DATE, encounter.getPeriod().getStart()));
        });
        return encounterList;
    }

    /**
     * {@inheritDoc}
     */
    public PrescriptionHistoryDTO getPrescribedDetails(RequestDTO request) {
        if (Objects.isNull(request.getPatientReference())) {
            throw new SpiceValidation(2003);
        }
        if (Objects.nonNull(request.getEncounterId())) {
            return getPrescriptionHistoryByEncounter(request);
        } else {
            List<Map<String, Object>> encounters = getEncounterHistory(request);
            if (encounters.isEmpty()) {
                return new PrescriptionHistoryDTO();
            } else {
                String encounterId = (String) encounters.get(0).get(Constants.ID);
                request.setEncounterId(encounterId);
                PrescriptionHistoryDTO prescriptionHistory = getPrescriptionHistoryByEncounter(request);
                prescriptionHistory.setHistory(encounters);
                return prescriptionHistory;
            }
        }
    }

    /**
     * Get prescription history by encounter
     *
     * @param requestDTO
     * @return PrescriptionHistoryDTO
     */
    private PrescriptionHistoryDTO getPrescriptionHistoryByEncounter(RequestDTO requestDTO) {
        PrescriptionHistoryDTO prescriptionHistory = new PrescriptionHistoryDTO();
        String encounterUrl = String.format(Constants.GET_ENCOUNTER_BY_ID_QUERY, requestDTO.getEncounterId());
        Bundle encounterBundle = restApiUtil.getBatchRequest(encounterUrl);
        encounterBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof Encounter encounter) {
                prescriptionHistory.setEncounterId(encounter.getIdPart());
                prescriptionHistory.setDateOfReview(encounter.getPeriod().getStart());
                prescriptionHistory.setPatientReference(encounter.getSubject().getReferenceElement().getIdPart());
            }
        });
        String prescriptionUrl = String.format(Constants.PRESCRIPTION_LIST_PARAMS, requestDTO.getPatientReference(),
                String.join(Constants.COMMA, List.of(Constants.COMPLETED_SMALLER_CASE, Constants.ACTIVE)));
        Bundle prescriptionBundle = restApiUtil.getBatchRequest(prescriptionUrl);
        List<String> medicationIds = prescriptionBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(MedicationRequest.class::isInstance)
                .map(resource -> resource.getIdPart())
                .collect(Collectors.toList());
        prescriptionHistory.setPrescriptions(getPrescriptionHistoryByMedicationIds(medicationIds, requestDTO.getEncounterId()));
        return prescriptionHistory;
    }

    /**
     * Get prescription history by medication ids
     *
     * @param medicationIds
     * @param encounterId
     * @return List of PrescriptionDTO
     */
    private List<PrescriptionDTO> getPrescriptionHistoryByMedicationIds(List<String> medicationIds, String encounterId) {
        List<PrescriptionDTO> prescriptions = new ArrayList<>();
        for (String medicationId : medicationIds) {
            String prescriptionHistoryUrl = String.format(Constants.MEDICATION_REQUEST_HISTORY, medicationId);
            Bundle prescriptionHistoryBundle = restApiUtil.getBatchRequest(prescriptionHistoryUrl);
            MedicationRequest latestMedication = (MedicationRequest) prescriptionHistoryBundle.getEntry().stream()
                    .map(Bundle.BundleEntryComponent::getResource)
                    .filter(MedicationRequest.class::isInstance)
                    .filter(medicationRequest -> ((MedicationRequest) medicationRequest).getEncounter().getReference()
                            .equals(StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                                    Constants.FORWARD_SLASH, encounterId))).findFirst().orElse(null);
            if (Objects.nonNull(latestMedication)) {
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(latestMedication);
                prescriptionDTO.setPrescriptionId(latestMedication.getIdPart());
                prescriptions.add(prescriptionDTO);
            }
        }
        return prescriptions;
    }

    /**
     * {@inheritDoc}
     */
    public List<PrescriptionDTO> getPrescriptionsByEncounter(String encounterId, String patientReference) {
        String prescriptionUrl = String.format(Constants.PRESCRIPTION_LIST_PARAMS, patientReference,
                String.join(Constants.COMMA, List.of(Constants.COMPLETED_SMALLER_CASE, Constants.ACTIVE)));
        Bundle prescriptionBundle = restApiUtil.getBatchRequest(prescriptionUrl);
        List<String> medicationIds = prescriptionBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(MedicationRequest.class::isInstance)
                .map(resource -> resource.getIdPart())
                .collect(Collectors.toList());
        return getPrescriptionHistoryByMedicationIds(medicationIds, encounterId);
    }

    /**
     * {@inheritDoc}
     */
    public List<PrescriptionDTO> getPrescriptionHistory(RequestDTO request) {
        String url = String.format(Constants.MEDICATION_REQUEST_HISTORY, request.getPrescriptionId());
        Bundle prescriptionBundle = restApiUtil.getBatchRequest(url);
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        prescriptionBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                prescriptionDTOList.add(prescriptionDTO);
            }
        });
        return prescriptionDTOList;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removePrescription(PrescriptionRequestDTO prescriptionRequestDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle medicationBundle = getMedicationRequestById(Set.of(prescriptionRequestDTO.getPrescriptionId()));
        medicationBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof MedicationRequest medicationRequest) {
                medicationRequest.setStatus(MedicationRequest.MedicationRequestStatus.COMPLETED);
                Annotation annotation = new Annotation();
                annotation.setText(prescriptionRequestDTO.getDiscontinuedReason());
                annotation.setTime(new Date());
                medicationRequest.addNote(annotation);
                fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.FORWARD_SLASH, medicationRequest.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, medicationRequest.getIdPart()),
                        Bundle.HTTPVerb.PUT, medicationRequest, bundle, prescriptionRequestDTO.getProvenance());
                restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
            }
        });
    }
}
