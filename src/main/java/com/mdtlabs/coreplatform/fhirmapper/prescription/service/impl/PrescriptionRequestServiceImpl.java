package com.mdtlabs.coreplatform.fhirmapper.prescription.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Duration;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.NcdMedicalReviewEncounterResolver;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.prescription.service.PrescriptionRequestService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;

/**
 * Implementation of the MedicationRequestService implementation.
 * This class provides methods to handle medical request-related operations.
 *
 * @author Yogeshwaran Mohan created on Apr 17, 2024
 */
@Service
public class PrescriptionRequestServiceImpl implements PrescriptionRequestService {

    private final PatientService patientService;

    private final FhirUtils fhirUtils;

    private final RestApiUtil restApiUtil;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    private final FhirAssessmentMapper fhirAssessmentMapper;

    private final FhirMapper fhirMapper;

    private final CommonConverter commonConverter;

    private final PatientConverter patientConverter;

    private final AdminServiceApiInterface adminServiceApiInterface;

    private final NcdMedicalReviewEncounterResolver ncdMedicalReviewEncounterResolver;

    public PrescriptionRequestServiceImpl(PatientService patientService, FhirUtils fhirUtils, RestApiUtil restApiUtil,
                                          FhirAssessmentMapper fhirAssessmentMapper, FhirMapper fhirMapper,
                                          CommonConverter commonConverter, PatientConverter patientConverter,
                                          AdminServiceApiInterface adminServiceApiInterface,
                                          NcdMedicalReviewEncounterResolver ncdMedicalReviewEncounterResolver) {
        this.patientService = patientService;
        this.fhirUtils = fhirUtils;
        this.restApiUtil = restApiUtil;
        this.fhirAssessmentMapper = fhirAssessmentMapper;
        this.fhirMapper = fhirMapper;
        this.commonConverter = commonConverter;
        this.patientConverter = patientConverter;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.ncdMedicalReviewEncounterResolver = ncdMedicalReviewEncounterResolver;
    }

    /**
     * Resolves the single shared {@code ncdmedicalreview} Encounter for the given visit and tags it
     * {@code prescription-status: Prescribed}, posting it immediately so callers always receive a real,
     * persisted encounter id to attach {@link MedicationRequest}s to.
     *
     * @param encounterDetails Encounter Details dto
     * @return the real (persisted) id of the shared Encounter
     */
    private String resolveNcdMedicalReviewEncounterId(EncounterDetailsDTO encounterDetails) {
        Bundle transactionBundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        NcdMedicalReviewEncounterResolver.ResolvedEncounter resolvedEncounter = ncdMedicalReviewEncounterResolver.resolveOrBuild(
                encounterDetails.getPatientVisitId(), fhirUtils.getIdFromReference(encounterDetails.getPatientReference()),
                encounterDetails.getMemberId(), encounterDetails.getVillageId(), encounterDetails.getProvenance());
        Encounter encounter = resolvedEncounter.encounter();
        boolean hasPrescriptionStatus = encounter.getIdentifier().stream()
                .anyMatch(identifier -> FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL.equals(identifier.getSystem()));
        if (!hasPrescriptionStatus) {
            encounter.addIdentifier().setSystem(FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL).setValue(Constants.PRESCRIBED);
        }
        if (resolvedEncounter.isNew()) {
            commonConverter.setEncounterDetailsInBundle(transactionBundle, encounter, FhirConstants.ENCOUNTER_IDENTIFIER_URL,
                    encounterDetails.getProvenance());
            transactionBundle.getEntry().getLast().getRequest().setIfNoneExist(
                    ncdMedicalReviewEncounterResolver.getConditionalCreateMatchUrl(encounterDetails.getPatientVisitId()));
        } else if (!hasPrescriptionStatus || resolvedEncounter.needsUpdate()) {
            fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, encounter.getIdPart()),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, encounter.getIdPart()),
                    Bundle.HTTPVerb.PUT, encounter, transactionBundle, encounterDetails.getProvenance());
        }
        if (!transactionBundle.hasEntry()) {
            // The shared Encounter already exists and already carries prescription-status
            // (e.g. a repeat submission for this visit) - nothing to persist here.
            return encounter.getIdPart();
        }
        ResponseEntity<FhirResponseDTO> responseData = restApiUtil.postBatchRequest(fhirUtils.getFhirBaseUrl(),
                restApiUtil.constructRequestEntity(transactionBundle));
        if (Objects.isNull(responseData.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> fhirResponse = fhirUtils.getFhirIdsFromResponse(responseData.getBody());
        return Objects.nonNull(fhirResponse.get(String.valueOf(ResourceType.Encounter)))
                && !fhirResponse.get(String.valueOf(ResourceType.Encounter)).isEmpty()
                ? fhirResponse.get(String.valueOf(ResourceType.Encounter)).getFirst()
                : encounter.getIdPart();
    }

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
     * Adds list of prescriptionDTO in medicationRequest resource
     * This method constructs a resource based on prescription
     *
     * @param prescriptionToSave The list of prescription review DTO containing the data for
     *                           adding medication-request reference.
     * @param encounterDetails   encounter details
     * @param bundle             bundle object
     */

    public void createNcdMedicationRequest(List<PrescriptionDTO> prescriptionToSave,
                                        EncounterDetailsDTO encounterDetails, Bundle bundle) {
        String signatureRef = fhirAssessmentMapper.createObservation(encounterDetails, Constants.SIGNATURE,
                Constants.PRESCRIPTION, encounterDetails.getSignature(), bundle);
        prescriptionToSave.forEach(prescriptionRequest -> {
            MedicationRequest medicationRequest = new MedicationRequest();
            medicationRequest.setSubject(new Reference(encounterDetails.getPatientReference()));
            medicationRequest.setRequester(new Reference(String.format(FhirConstants.RELATED_PERSON_ID,
                    encounterDetails.getMemberId())));
            medicationRequest.setPerformer(new Reference(String.format(FhirConstants.PRACTITIONER_ID,
                    encounterDetails.getProvenance().getUserId())));
            medicationRequest.setReported(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                    encounterDetails.getProvenance().getOrganizationId())));
            String uuid = fhirUtils.getUniqueId();
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL, uuid);
            medicationRequest.setEncounter(new Reference(String.format(FhirConstants.ENCOUNTER_ID, encounterDetails.getNcdMedicalReviewEncounterId())));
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
               Bundle prescriptionBundleWithOutStatus = getPrescriptionBundleWithoutStatus(requestDTO);
        Integer regimeNumber = 0;
        for (Bundle.BundleEntryComponent entry : prescriptionBundleWithOutStatus.getEntry()) {
            if (entry.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                if (!Objects.isNull(prescriptionDTO.getRegimenLine())) {
                    if (regimeNumber < prescriptionDTO.getRegimenLine()) {
                        regimeNumber = prescriptionDTO.getRegimenLine();
                    }
                }
            }
        };
        Integer finalRegimeNumber = regimeNumber;
        Bundle prescriptionBundle = getPrescriptionBundle(requestDTO);
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        prescriptionBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                prescriptionDTO.setRegimenLine(finalRegimeNumber);

                prescriptionDTOList.add(prescriptionDTO);
            }
        });
        return prescriptionDTOList;
    }

    /**
     * {@inheritDoc}
     */
    public List<PrescriptionDTO> getPrescriptionsGroupedByRegimenLine(RequestDTO requestDTO) {
        Bundle prescriptionBundle = getPrescriptionBundleWithoutStatus(requestDTO);
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        prescriptionBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                prescriptionDTOList.addAll(getPrescriptionHistoryById(prescriptionDTO.getPrescriptionId()));
            }
        });
        Map<Integer, List<PrescriptionDTO>> groupedMap = prescriptionDTOList.stream()
                .filter(prescription -> Objects.nonNull(prescription.getRegimenLine()))
                .collect(Collectors.groupingBy(PrescriptionDTO::getRegimenLine,
                        () -> new TreeMap<>(Collections.reverseOrder()), Collectors.toList()));
        List<PrescriptionDTO> regimenList = new ArrayList<>();
        regimenList.add(convertToPrescription(getPrescriptions(requestDTO)));
    	if (!regimenList.isEmpty()) {
            regimenList.getFirst().setRegimenLine(null);
            regimenList.getFirst().setReasonsForChange(null);
        }
        int limit = requestDTO.getLimit();
        groupedMap = removeDuplicates(groupedMap);
        for (Integer key : groupedMap.keySet()) {
            limit--;
            if (limit <= Constants.ZERO) {
                break;
            }
            regimenList.add(convertToPrescription(groupedMap.get(key)));
        }
        return regimenList;
    }

    /**
     * Remove Duplicate PrescriptionDTO in Regime List
     *
     * @param value Regime Group
     * @return Result Regime group
     */
    private Map<Integer, List<PrescriptionDTO>> removeDuplicates(Map<Integer, List<PrescriptionDTO>> value) {
        if (value == null) {
            return Collections.emptyMap();
        }
        Map<Integer, List<PrescriptionDTO>> result = new HashMap<>();
        for (Map.Entry<Integer, List<PrescriptionDTO>> entry : value.entrySet()) {
            Integer key = entry.getKey();
            List<PrescriptionDTO> prescriptionList = entry.getValue();
            if (prescriptionList == null || prescriptionList.isEmpty()) {
                result.put(key, Collections.emptyList());
                continue;
            }
            List<PrescriptionDTO> uniqueItems = new ArrayList<>(
                    prescriptionList.stream()
                            .filter(Objects::nonNull)
                            .filter(dto -> dto.getPrescriptionId() != null)
                            .collect(Collectors.toMap(
                                    PrescriptionDTO::getPrescriptionId,
                                    item -> item,
                                    (existing, replacement) -> existing
                            ))
                            .values()
            );

            result.put(key, uniqueItems);
        }
        return result;
    }

    /**
     * Returns a list of prescriptions for the given request without status.
     * This method constructs a resource based on the request DTO.
     *
     * @param requestDTO The request DTO containing the data for adding medication-request reference.
     * @return Bundle which is the result of the operation.
     */
    private Bundle getPrescriptionBundleWithoutStatus(RequestDTO requestDTO) {
        String url = String.format(Constants.PRESCRIPTION_LIST_PARAMS_WITHOUT_STATUS, requestDTO.getPatientReference(), Constants.NINE_NINE_NINE_NINE);
        if (Objects.nonNull(requestDTO.getCategory())) {
            url = StringUtil.concatString(url, String.format(Constants.IDENTIFIER_QUERY,
                    StringUtil.concatString(FhirIdentifierConstants.PRESCRIBED_CATEGORY_URL,
                            Constants.VERTICAL_BAR,
                            requestDTO.getCategory())));
        }
        return restApiUtil.getBatchRequest(url);
    }

    /**
     * Resolves the prescription start date. Explicit {@code prescribedSince} wins;
     * otherwise falls back to encounter or request provenance (historical visit date
     * during migration), then current time for live prescribing.
     */
    private Date resolvePrescribedSince(PrescriptionDTO prescriptionDTO,
                                        PrescriptionRequestDTO prescriptionRequestDTO) {
        if (Objects.nonNull(prescriptionDTO.getPrescribedSince())) {
            return prescriptionDTO.getPrescribedSince();
        }
        EncounterDetailsDTO encounter = prescriptionRequestDTO.getEncounter();
        if (Objects.nonNull(encounter) && Objects.nonNull(encounter.getProvenance())
                && Objects.nonNull(encounter.getProvenance().getModifiedDate())) {
            return encounter.getProvenance().getModifiedDate();
        }
        if (Objects.nonNull(prescriptionRequestDTO.getProvenance())
                && Objects.nonNull(prescriptionRequestDTO.getProvenance().getModifiedDate())) {
            return prescriptionRequestDTO.getProvenance().getModifiedDate();
        }
        return new Date();
    }

    private PrescriptionDTO convertToPrescription(List<PrescriptionDTO> prescriptions) {
        PrescriptionDTO prescriptionDTO = new PrescriptionDTO();
        String medicationName = Constants.EMPTY_STRING;
        Date startDate = null;
        Date endDate = null;
        for (PrescriptionDTO item : prescriptions) {
            prescriptionDTO.setRegimenLine(item.getRegimenLine());
            prescriptionDTO.setReasonsForChange(item.getReasonsForChange());
            medicationName = StringUtil.concatString(medicationName, item.getMedicationName(), Constants.COMMA,
                    Constants.EMPTY_SPACE);
            startDate = Objects.nonNull(startDate) ? startDate.before(item.getPrescribedSince()) ? startDate :
                    item.getPrescribedSince() : item.getPrescribedSince();
            endDate = Objects.nonNull(endDate) ? endDate.after(item.getEndDate()) ? endDate :
                    item.getEndDate() : item.getEndDate();
        }
        prescriptionDTO.setMedicationName(medicationName.length() > Constants.TWO ? medicationName.substring(Constants.ZERO,
                medicationName.length() - Constants.TWO) : Constants.HIGHFIN);
        prescriptionDTO.setPrescribedSince(startDate);
        prescriptionDTO.setEndDate(endDate);
        return prescriptionDTO;
    }
    /**
     * Retrieves the prescription history for a given patient ID.
     *
     * @param id the unique identifier of the patient whose prescription history is to be retrieved
     * @return a list of PrescriptionDTO objects representing the prescription history of the patient
     */
    private List<PrescriptionDTO> getPrescriptionHistoryById(String id) {
        Bundle bundle = restApiUtil.getBatchRequest(String.format(Constants.MEDICATION_REQUEST_HISTORY, id));
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof MedicationRequest medicationRequest) {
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
                if (Constants.HIV.equalsIgnoreCase(prescriptionDTO.getCategoryName())) {
                    prescriptionDTO.setReasonsForChange(prescriptionRequestDTO.getReasonsForChange());
                    prescriptionDTO.setRegimenLine(prescriptionRequestDTO.getRegimenLine());
                }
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
     * Updates all HIV-related prescriptions in the provided PrescriptionRequestDTO by adding
     * reasons for change and regimen line information. It modifies existing prescriptions
     * marked with the HIV category and adds additional prescriptions if they are not part
     * of the provided prescription request.
     *
     * @param prescriptionRequestDTO The DTO containing prescriptions to be updated.
     * @param patientReference The unique identifier for the patient.
     * @param memberReference The unique identifier for the member.
     * @return The updated PrescriptionRequestDTO with reasons for change and regimen line
     *         added to HIV-related prescriptions.
     */
    private PrescriptionRequestDTO addReasonsForChangeInAllHIVMedicines(PrescriptionRequestDTO prescriptionRequestDTO,
                                                                       String patientReference,
                                                                       String memberReference) {
        Integer regimenLine = prescriptionRequestDTO.getRegimenLine();
        String reasonsForChange = prescriptionRequestDTO.getReasonsForChange();
        Set<String> prescriptionIds = new HashSet<>();
        prescriptionRequestDTO.getPrescriptions().forEach(prescriptionDTO -> {
            if (Constants.HIV.equalsIgnoreCase(prescriptionDTO.getCategoryName())
                    && Objects.nonNull(prescriptionDTO.getPrescriptionId())) {
                prescriptionIds.add(prescriptionDTO.getPrescriptionId());
                prescriptionDTO.setReasonsForChange(reasonsForChange);
                prescriptionDTO.setRegimenLine(regimenLine);
            }
        });

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setIsActive(Boolean.TRUE);
        requestDTO.setCategory(Constants.HIV.toUpperCase());
        requestDTO.setPatientReference(patientReference);
        requestDTO.setMemberReference(memberReference);
        for (PrescriptionDTO prescriptionDTO: getPrescriptions(requestDTO)) {
            if (!prescriptionIds.contains(prescriptionDTO.getPrescriptionId())) {
                prescriptionDTO.setReasonsForChange(reasonsForChange);
                prescriptionDTO.setRegimenLine(regimenLine);
                prescriptionRequestDTO.getPrescriptions().add(prescriptionDTO);
            }
        }
        return prescriptionRequestDTO;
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
     * Adds list of prescriptionDTO in medicationRequest resource
     * This method constructs a resource based on prescription
     *
     * @param prescriptionToUpdate The list of prescription review DTO containing the data for adding medication-request reference.
     * @param encounterDetails     encounter details
     * @return the prescriptionId/medicationName pairs updated for each entry in {@code prescriptionToUpdate}.
     */
    private List<Map<String, String>> updateNcdMedicationRequest(Map<String, PrescriptionDTO> prescriptionToUpdate, EncounterDetailsDTO encounterDetails, Bundle bundle) {
        Bundle bundleRequest = getMedicationRequestById(prescriptionToUpdate.keySet());
        List<Map<String, String>> updatedPrescriptions = new ArrayList<>();
        bundleRequest.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionDTO prescription = prescriptionToUpdate.get(medicationRequest.getIdPart());
                medicationRequest.setSubject(new Reference(encounterDetails.getPatientReference()));
                medicationRequest.setRequester(new Reference(String.format(FhirConstants.RELATED_PERSON_ID,
                        encounterDetails.getMemberId())));
                medicationRequest.setPerformer(new Reference(String.format(FhirConstants.PRACTITIONER_ID,
                        encounterDetails.getProvenance().getUserId())));
                medicationRequest.setReported(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                        encounterDetails.getProvenance().getOrganizationId())));
                medicationRequest.setEncounter(new Reference(String.format(FhirConstants.ENCOUNTER_ID, encounterDetails.getNcdMedicalReviewEncounterId())));
                medicationRequest = fhirAssessmentMapper.mapMedicationRequest(prescription, medicationRequest);
                setInitialDispenseRequest(medicationRequest);
                fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.FORWARD_SLASH, medicationRequest.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, medicationRequest.getIdPart()),
                        Bundle.HTTPVerb.PUT, medicationRequest, bundle, encounterDetails.getProvenance());
                Map<String, String> updatedPrescription = new HashMap<>();
                updatedPrescription.put(Constants.KEY_PRESCRIPTION_ID, medicationRequest.getIdPart());
                updatedPrescription.put(Constants.KEY_MEDICATION_NAME,
                        Objects.nonNull(prescription) ? prescription.getMedicationName() : null);
                updatedPrescriptions.add(updatedPrescription);
            }
        });
        return updatedPrescriptions;
    }

    /**
     * <p>
     *  Sets initial dispense of Medication request while updating prescription
     * </p>
     *
     * @param medicationRequest The Fhir MedicationRequest entity
     */
    private void setInitialDispenseRequest(MedicationRequest medicationRequest) {
        if (Objects.nonNull(medicationRequest.getDispenseRequest())) {
            Duration duration = new Duration();
            duration.setValue(Constants.ZERO);
            medicationRequest.getDispenseRequest().setExpectedSupplyDuration(duration);
            medicationRequest.getDispenseRequest().getInitialFill().getDuration().
                    setValue(Constants.ZERO);
        }
    }

    /**
     * returns bundle of  medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param requestDTO The prescription review DTO containing the data for adding medication-request reference.
     * @return Bundle which is the result of the operation.
     */
    private Bundle getPrescriptionBundle(RequestDTO requestDTO) {
        String url = String.format(Constants.PRESCRIPTION_LIST_PARAMS_WITH_COUNT, requestDTO.getPatientReference(),
                Boolean.FALSE.equals(requestDTO.getIsActive()) ? Constants.COMPLETED_SMALLER_CASE : Constants.ACTIVE,
                Objects.equals(requestDTO.getLimit(), Constants.ZERO) ? Constants.NINE_NINE_NINE_NINE : requestDTO.getLimit());
        if (Objects.nonNull(requestDTO.getCategory())) {
            url = StringUtil.concatString(url, String.format(Constants.IDENTIFIER_QUERY,
                    StringUtil.concatString(FhirIdentifierConstants.PRESCRIBED_CATEGORY_URL,
                            Constants.VERTICAL_BAR,
                            requestDTO.getCategory())));
        }
        return restApiUtil.getBatchRequest(url);
    }

    /**
     * returns bundle of  medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param requestDTO The prescription review DTO containing the data for adding medication-request reference.
     * @return Bundle which is the result of the operation.
     */
    private Bundle getNcdPrescriptionBundle(RequestDTO requestDTO) {
        String url = null;

        if (requestDTO.getIsActive()) {
            url = String.format(Constants.ACTIVE_PRESCRIPTION_LIST_PARAMS, requestDTO.getPatientReference());
        } else {
            url = String.format(Constants.PRESCRIPTION_LIST_PARAMS, requestDTO.getPatientReference(),
                    MedicationRequest.MedicationRequestStatus.CANCELLED.toString().toLowerCase());
        }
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
     * <p>
     * Get encounter history of patient.
     * </p>
     *
     * @param request
     * @return List<Map < String, Object>>
     */
    private List<Map<String, Object>> getNcdEncounterHistory(RequestDTO request) {
        List<Map<String, Object>> encounterList = new ArrayList<>();
        String url = String.format(Constants.GET_PRESCRIPTION_VISIT_ENCOUNTER_QUERY, request.getPatientReference(),
                StringUtil.concatString(FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL, Constants.VERTICAL_BAR,
                        Constants.PRESCRIBED));
        Bundle bundle = restApiUtil.getBatchRequest(url);
        bundle.getEntry().stream().forEach(resource -> {
            Encounter encounter = (Encounter) resource.getResource();
            if (checkVisitEncounterOrNot(encounter)) {
                encounterList.add(Map.of(Constants.ID, encounter.getIdPart(),
                        Constants.DATE, encounter.getPeriod().getStart()));
            }
        });
        return encounterList;
    }

    /**
     * <p> Checks whether the given encounter is
     *  medical review visit encounter or not using identifier
     * </p>
     *
     * @param encounter  FHIR Encounter entity
     * @return true if encounter is medical review visit encounter
     */
    private boolean checkVisitEncounterOrNot(Encounter encounter) {
        String[] status = { Constants.EMPTY_STRING };
        encounter.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .ifPresent(value -> status[Constants.ZERO] = value);
        return status[Constants.ZERO].equals(Constants.MEDICAL_REVIEW_VISIT_ENCOUNTER_TYPE);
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
     * {@inheritDoc}
     */
    public PrescriptionHistoryDTO getNcdPrescribedDetails(RequestDTO request) {
        if (Objects.isNull(request.getPatientReference())) {
            throw new SpiceValidation(2003);
        }
        if (Objects.nonNull(request.getPatientVisitId())) {
            return getPrescriptionHistoryByVisitId(request);
        } else {
            List<Map<String, Object>> encounters = getNcdEncounterHistory(request);
            if (encounters.isEmpty()) {
                return new PrescriptionHistoryDTO();
            } else {
                String encounterId = (String) encounters.getLast().get(Constants.ID);
                request.setPatientVisitId(encounterId);
                PrescriptionHistoryDTO prescriptionHistory = getPrescriptionHistoryByVisitId(request);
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
                    .filter(medicationRequest -> StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                            Constants.FORWARD_SLASH, encounterId).equals(((MedicationRequest) medicationRequest)
                            .getEncounter().getReference())).findFirst().orElse(null);
            if (Objects.nonNull(latestMedication)) {
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(latestMedication);
                prescriptionDTO.setPrescriptionId(latestMedication.getIdPart());
                prescriptions.add(prescriptionDTO);
            }
        }
        return prescriptions;
    }

    /**
     * <p>
     * Gets prescription history using prescription ids
     * </p>
     *
     * @param prescriptionIds   it contains list of prescription ids
     * @param encounterId      it contains the encounter id
     * @return The List of PrescriptionDTO entity
     */
    private List<PrescriptionDTO> getPrescriptionHistoryByPrescriptionIds(List<String> prescriptionIds,
                                                                          String encounterId) {
        List<MedicationRequest> medicationRequests = new ArrayList<>();
        List<PrescriptionDTO> prescriptions = new ArrayList<>();
        for (String prescriptionId : prescriptionIds) {
            String prescriptionHistoryUrl = String.format(Constants.MEDICATION_REQUEST_HISTORY, prescriptionId);
            Bundle prescriptionHistoryBundle = restApiUtil.getBatchRequest(prescriptionHistoryUrl);
            filterByEncounterIds(prescriptionHistoryBundle, encounterId, medicationRequests);
        }
        medicationRequests.sort(Comparator.comparing(medicationRequest
                -> medicationRequest.getMeta().getLastUpdated()));
        medicationRequests.forEach(medicationRequest -> {
            PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
            prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
            prescriptions.add(prescriptionDTO);
        });
        return prescriptions;
    }

    /**
     * <p>
     * Set and Filter Fhir Medication Request using encounter ids
     * </p>
     *
     * @param prescriptionHistoryBundle   Fhir medication request history bundle
     * @param visitId                it contains list of encounter ids
     * @param medicationRequests          it contains list of Medication requests
     */
    private void filterByEncounterIds(Bundle prescriptionHistoryBundle, String visitId,
                                      List<MedicationRequest> medicationRequests) {
        MedicationRequest prescription = prescriptionHistoryBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(MedicationRequest.class::isInstance)
                .map(MedicationRequest.class::cast)
                .filter(medicationRequest -> {
                    String encounterReference = medicationRequest.getEncounter().getReference();
                    if (checkIsPrescribed(medicationRequest) &&
                            encounterReference != null && encounterReference.contains(Constants.FORWARD_SLASH)) {
                        String encounterId = encounterReference.split(Constants.FORWARD_SLASH)[Constants.ONE];
                        return visitId.equals(encounterId);
                    }
                    return false;
                }).findFirst().orElse(null);
        if (Objects.nonNull(prescription)) {
            medicationRequests.add(prescription);
        }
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
    public List<PrescriptionDTO> getNcdPrescriptionHistory(RequestDTO request) {
        String url = String.format(Constants.MEDICATION_REQUEST_HISTORY, request.getPrescriptionId());
        Bundle prescriptionBundle = restApiUtil.getBatchRequest(url);
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        prescriptionBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof MedicationRequest medicationRequest) {
                if (checkIsPrescribed(medicationRequest)
                        && !medicationRequest.getStatus().equals(MedicationRequest.MedicationRequestStatus.CANCELLED)) {
                    PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                    prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                    prescriptionDTOList.add(prescriptionDTO);
                }
            }
        });
        return prescriptionDTOList;
    }

    /**
     * <p> Checks whether the given medication request is
     *  prescribed or not based on identifier
     * </p>
     *
     * @param medicationRequest  FHIR MedicationRequest entity
     *
     * @return true if medication request is prescribed
     */
    private boolean checkIsPrescribed(MedicationRequest medicationRequest) {
        String[] status = { Constants.EMPTY_STRING };
        medicationRequest.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .ifPresent(value -> status[Constants.ZERO] = value);
        return status[Constants.ZERO].equals(Constants.PRESCRIBED);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removePrescription(List<PrescriptionRequestDTO> prescriptionRequestList,
                                   MedicationRequest.MedicationRequestStatus status) {
        Map<String, PrescriptionRequestDTO> prescriptionIdMap = prescriptionRequestList.stream()
                .collect(Collectors.toMap(PrescriptionRequestDTO::getPrescriptionId, prescription -> prescription, (existing, replacement) -> existing));
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle medicationBundle = getMedicationRequestById(prescriptionIdMap.keySet());
        medicationBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof MedicationRequest medicationRequest) {
                fhirAssessmentMapper.updateMedicationIdentifier(medicationRequest,
                        FhirIdentifierConstants.MEDICATION_REASON_FOR_CHANGE, prescriptionRequestList.getFirst().getReasonsForChange());

                if (!Objects.isNull(prescriptionRequestList.getFirst().getRegimenLine())) {
                    fhirAssessmentMapper.updateMedicationIdentifier(medicationRequest,
                            FhirIdentifierConstants.MEDICATION_REGIMEN_LINE,
                            String.valueOf(prescriptionRequestList.getFirst().getRegimenLine()));
                }

                medicationRequest.setStatus(status);
                Annotation annotation = new Annotation();
                annotation.setText(Objects.nonNull(prescriptionIdMap.get(medicationRequest.getId())) ? prescriptionIdMap.get(medicationRequest.getId()).getDiscontinuedReason() : null);
                annotation.setTime(new Date());
                medicationRequest.addNote(annotation);
                fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.FORWARD_SLASH, medicationRequest.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, medicationRequest.getIdPart()),
                        Bundle.HTTPVerb.PUT, medicationRequest, bundle, Objects.nonNull(prescriptionIdMap.get(medicationRequest.getId())) ? prescriptionIdMap.get(medicationRequest.getId()).getProvenance() : null);
            }
        });
        if (Objects.nonNull(bundle.getEntry()) && !bundle.getEntry().isEmpty()) {
            restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
        }
    }

    /**
     * Updates the regimen line for non-removed medicines based on the provided prescription request list
     * and prescription ID map. Updates the medication request and manages prescription details in the bundle.
     *
     * @param prescriptionRequestList List of {@link PrescriptionRequestDTO} containing prescription details.
     *                                This list is used to derive regimen line and reasons for change.
     * @param prescriptionIdMap       Map containing prescription IDs as keys and their corresponding
     *                                {@link PrescriptionRequestDTO} as values to be processed.
     * @param bundle                  The {@link Bundle} object used to group and manage resources related
     *                                to the patient's medication and prescription details.
     */
    private void updateRegimenLineForNonRemovedMedicines(List<PrescriptionRequestDTO> prescriptionRequestList,
                                                         Map<String, PrescriptionRequestDTO> prescriptionIdMap,
                                                         Bundle bundle) {
        if (!prescriptionRequestList.isEmpty()
                && Objects.nonNull(prescriptionRequestList.getFirst().getReasonsForChange())
                && Objects.nonNull(prescriptionRequestList.getFirst().getRegimenLine())) {
            prescriptionIdMap.keySet().forEach(id -> {
                PrescriptionDTO prescriptionDTO = new PrescriptionDTO();
                prescriptionDTO.setPrescriptionId(id);
                prescriptionRequestList.getFirst().getPrescriptions().add(prescriptionDTO);

            });
            PrescriptionRequestDTO prescriptionRequestDTO =
                    addReasonsForChangeInAllHIVMedicines(prescriptionRequestList.getFirst(),
                            prescriptionRequestList.getFirst().getEncounter().getPatientReference(),
                            prescriptionRequestList.getFirst().getEncounter().getMemberId());
            Map<String, PrescriptionDTO> toUpdateRegimenLine = new HashMap<>();
            for (PrescriptionDTO prescriptionDTO: prescriptionRequestDTO.getPrescriptions()) {
                if (!prescriptionIdMap.containsKey(prescriptionDTO.getPrescriptionId())) {
                    toUpdateRegimenLine.put(prescriptionDTO.getPrescriptionId(), prescriptionDTO);
                }
            }
            updateMedicationRequest(toUpdateRegimenLine,
                    StringUtil.concatString(ResourceType.Patient.toString(), Constants.FORWARD_SLASH,
                            prescriptionRequestList.getFirst().getEncounter().getPatientReference()),
                    prescriptionRequestList.getFirst().getEncounter(), bundle);

        }
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, Object> createOrUpdateNcdPrescription(PrescriptionRequestDTO prescriptionRequestDTO) {
        List<PrescriptionDTO> prescriptionToSave = new ArrayList<>();
        Map<String, PrescriptionDTO> prescriptionToUpdate = new HashMap<>();
        List<PrescriptionDTO> prescriptions = Objects.nonNull(prescriptionRequestDTO.getPrescriptions()) ?
                prescriptionRequestDTO.getPrescriptions() : new ArrayList<>();
        if (prescriptions.isEmpty()) {
            throw new DataNotAcceptableException(1011);
        }
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        setPatientReferenceInEncounter(prescriptionRequestDTO, bundle);
        prescriptionRequestDTO.getEncounter().setSignature(prescriptionRequestDTO.getSignature());
        prescriptions.forEach(prescriptionDTO -> {
            if (prescriptionDTO.getPrescribedDays() < Constants.ZERO) {
                throw new DataNotAcceptableException(5002);
            }
            prescriptionDTO.setPrescribedSince(
                    resolvePrescribedSince(prescriptionDTO, prescriptionRequestDTO));
            if (Objects.isNull(prescriptionDTO.getPrescriptionId())) {
                prescriptionToSave.add(prescriptionDTO);
            } else {
                prescriptionToUpdate.put(prescriptionDTO.getPrescriptionId(), prescriptionDTO);
            }
        });
        String ncdMedicalReviewEncounterId = resolveNcdMedicalReviewEncounterId(prescriptionRequestDTO.getEncounter());
        prescriptionRequestDTO.getEncounter().setNcdMedicalReviewEncounterId(ncdMedicalReviewEncounterId);
        List<Map<String, String>> updatedPrescriptions = new ArrayList<>();
        if (!prescriptionToSave.isEmpty()) {
            createNcdMedicationRequest(prescriptionToSave, prescriptionRequestDTO.getEncounter(), bundle);
        }
        if (!prescriptionToUpdate.isEmpty()) {
            updatedPrescriptions = updateNcdMedicationRequest(prescriptionToUpdate, prescriptionRequestDTO.getEncounter(), bundle);
        }
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, Object> response = new HashMap<>();
        Map<String, List<String>> fhirResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.put(Constants.KEY_ENCOUNTER_ID, ncdMedicalReviewEncounterId);
        response.put(Constants.KEY_PATIENT_REFERENCE, !Objects.isNull(fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT)) &&
                !fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).isEmpty() ?
                fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).getFirst() :
                fhirUtils.getIdFromReference(prescriptionRequestDTO.getEncounter().getPatientReference()));
        List<Map<String, String>> savedPrescriptions = mapCreatedPrescriptions(prescriptionToSave,
                fhirResponse.get(Constants.FHIR_RESOURCE_MEDICATION_REQUEST));
        List<Map<String, String>> prescriptionResults = new ArrayList<>(savedPrescriptions);
        prescriptionResults.addAll(updatedPrescriptions);
        response.put(Constants.KEY_PRESCRIPTIONS, prescriptionResults);
        return response;
    }

    /**
     * Pairs each newly created prescription with the actual FHIR id the server assigned to its
     * {@code MedicationRequest}, in the order the transaction bundle created them.
     *
     * @param prescriptionToSave     the prescriptions submitted for creation, in bundle order.
     * @param createdMedicationIds   the FHIR ids of the created {@code MedicationRequest} resources,
     *                               as resolved from the transaction bundle response.
     * @return the prescriptionId/medicationName entries for each created prescription.
     */
    private List<Map<String, String>> mapCreatedPrescriptions(List<PrescriptionDTO> prescriptionToSave,
                                                                List<String> createdMedicationIds) {
        List<String> resolvedIds = Objects.nonNull(createdMedicationIds) ? createdMedicationIds : new ArrayList<>();
        List<Map<String, String>> savedPrescriptions = new ArrayList<>();
        for (int i = 0; i < prescriptionToSave.size(); i++) {
            String fhirId = i < resolvedIds.size() ? resolvedIds.get(i) : null;
            Map<String, String> savedPrescription = new HashMap<>();
            savedPrescription.put(Constants.KEY_PRESCRIPTION_ID, fhirId);
            savedPrescription.put(Constants.KEY_MEDICATION_NAME, prescriptionToSave.get(i).getMedicationName());
            savedPrescriptions.add(savedPrescription);
        }
        return savedPrescriptions;
    }

    /**
     * <p> Set patient reference in medication request bundle</p>
     *
     * @param prescriptionRequestDTO The request review DTO containing
     *                               the data for adding medication-request reference.
     * @param bundle                 The FHIR bundle entity
     *
     */
    private void setPatientReferenceInEncounter(PrescriptionRequestDTO prescriptionRequestDTO, Bundle bundle) {
        String url = String.format(Constants.GET_MEMBER_ID, prescriptionRequestDTO.getEncounter().getMemberId());
        Bundle resultBundle = restApiUtil.getBatchRequest(url);
        RelatedPerson relatedPerson = (RelatedPerson) resultBundle.getEntry().getFirst().getResource();
        Patient patient = null;
        if (Objects.nonNull(relatedPerson.getPatient()) && Objects.nonNull(relatedPerson.getPatient().getReference())) {
            prescriptionRequestDTO.getEncounter().setPatientReference(
                    String.format(FhirConstants.PATIENT_ID,
                    relatedPerson.getPatient().getReference().split(Constants.FORWARD_SLASH)[Constants.ONE]));
        } else if(Objects.isNull(prescriptionRequestDTO.getEncounter().getPatientReference())) {
            ScreeningLogRequestDTO screeningLogRequestDTO = commonConverter.setPatientDetails(relatedPerson,
                    prescriptionRequestDTO.getEncounter().getProvenance().getOrganizationId());
            patient = patientConverter.createPatient(patient, screeningLogRequestDTO.getBioData(),
                    screeningLogRequestDTO.getBioMetrics(), relatedPerson.getBirthDate());
            patient.addIdentifier()
                    .setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                    .setValue(Constants.MEDICAL_REVIEW.toLowerCase());
            patient.setManagingOrganization(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                    prescriptionRequestDTO.getEncounter().getProvenance().getOrganizationId())));
            prescriptionRequestDTO.getEncounter().setPatientReference(FhirConstants.PATIENT_IDENTIFIER_URL);
            commonConverter.setPatientLinkComponentReference(patient, relatedPerson);
            String uuid = fhirUtils.getUniqueId();
            String id = StringUtil.concatString(Constants.PATIENT,
                    Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
            relatedPerson.setPatient(new Reference(id));
            setPatientReferenceInPatientVisit(prescriptionRequestDTO.getEncounter().getPatientVisitId(),
                    id, bundle, prescriptionRequestDTO.getEncounter().getProvenance());
            fhirUtils.setBundle(id, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                    Bundle.HTTPVerb.POST, patient, bundle, prescriptionRequestDTO.getEncounter().getProvenance());
            fhirUtils.setBundle(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, relatedPerson.getIdPart()),
                    Bundle.HTTPVerb.PUT, relatedPerson, bundle, prescriptionRequestDTO.getEncounter().getProvenance());
            prescriptionRequestDTO.getEncounter().setPatientReference(id);
        } else {
            prescriptionRequestDTO.getEncounter().setPatientReference(StringUtil.concatString(String.valueOf(ResourceType.Patient),
                    Constants.FORWARD_SLASH,
                    prescriptionRequestDTO.getEncounter().getPatientReference()));
        }
    }

    /**
     * <p> Set patient reference in patient visit encounter</p>
     *
     * @param patientVisitId  The visit id of the patient
     * @param patientId       The id of the patient
     * @param bundle          The FHIR bundle entity
     * @param provenanceDTO   The ProvenanceDTO entity
     *
     */
    private void setPatientReferenceInPatientVisit(String patientVisitId, String patientId,
                                                   Bundle bundle, ProvenanceDTO provenanceDTO) {
        String url = String.format(Constants.GET_ENCOUNTER_BY_ID_QUERY, patientVisitId);
        Bundle resultBundle = restApiUtil.getBatchRequest(url);
        Encounter encounter = (Encounter) resultBundle.getEntry().getFirst().getResource();
        encounter.setSubject(new Reference(patientId));
        fhirUtils.setBundle(String.format(FhirConstants.ENCOUNTER_ID, encounter.getIdPart()),
                StringUtil.concatString(Constants.FHIR_BASE_URL, encounter.getIdPart()),
                Bundle.HTTPVerb.PUT, encounter, bundle, provenanceDTO);
    }

    /**
     * returns list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param requestDTO The request review DTO containing the data for adding medication-request reference.
     * @return List<PrescriptionRequestDTO> which is the result of the operation.
     */
    @Override
    public List<PrescriptionDTO> getNcdPrescriptions(RequestDTO requestDTO) {
        Bundle prescriptionBundle = getNcdPrescriptionBundle(requestDTO);
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        prescriptionBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                prescriptionDTOList.add(prescriptionDTO);
            }
        });
        setMedicationDetails(prescriptionDTOList);
        return prescriptionDTOList;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PrescriptionDTO> listDispensePrescription(RequestDTO requestDTO) {
        requestDTO.setIsActive(Boolean.TRUE);
        Bundle prescriptionBundle = getPrescriptionBundle(requestDTO);
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        prescriptionBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                prescriptionDTOList.add(prescriptionDTO);
            }
        });
        setMedicationDetails(prescriptionDTOList);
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
    public Map<String, String> updateDispensePrescription(PrescriptionRequestDTO prescriptionRequestDTO) {
        Map<String, PrescriptionDTO> prescriptionToDispense = new HashMap<>();
        List<PrescriptionDTO> prescriptions = Objects.nonNull(prescriptionRequestDTO.getPrescriptions()) ?
                prescriptionRequestDTO.getPrescriptions() : new ArrayList<>();
        if (prescriptions.isEmpty()) {
            throw new DataNotAcceptableException(1011);
        }
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        patientService.setPatientReferenceInEncounterDetails(prescriptionRequestDTO.getEncounter(), bundle);
        prescriptionRequestDTO.getEncounter().setDispensed(Boolean.TRUE);
        prescriptions.forEach(prescriptionDTO -> {
            if (Objects.nonNull(prescriptionDTO.getPrescriptionId())) {
                prescriptionToDispense.put(prescriptionDTO.getPrescriptionId(), prescriptionDTO);
            }
        });
        if (!prescriptionToDispense.isEmpty()) {
            updateDispenseRequest(prescriptionToDispense, prescriptionRequestDTO.getEncounter(), bundle);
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
     * Adds list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param prescriptionToDispense The list of prescription review DTO containing the data for adding medication-request reference.
     * @param encounterDetails     encounter details
     */
    private void updateDispenseRequest(Map<String, PrescriptionDTO> prescriptionToDispense,
                                       EncounterDetailsDTO encounterDetails, Bundle bundle) {
        Bundle bundleRequest = getMedicationRequestById(prescriptionToDispense.keySet());
        bundleRequest.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionDTO prescription = prescriptionToDispense.get(medicationRequest.getIdPart());
                medicationRequest = fhirAssessmentMapper.UpdateDispenseRequest(prescription, medicationRequest);
                medicationRequest.getDispenseRequest().setPerformer(new Reference(String.format(
                        FhirConstants.ORGANIZATION_ID, encounterDetails.getProvenance().getOrganizationId())));
                medicationRequest.setRecorder(new Reference(String.format(FhirConstants.PRACTITIONER_ID,
                        encounterDetails.getProvenance().getUserId())));
                if (Objects.nonNull(encounterDetails.getPatientVisitId())) {
                    medicationRequest.setEncounter(new Reference(String.format(FhirConstants.ENCOUNTER_ID,
                            encounterDetails.getPatientVisitId())));
                }
                MedicationDispense medicationDispense = fhirAssessmentMapper.mapMedicationDispense(prescription, medicationRequest, encounterDetails);
                fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.FORWARD_SLASH, medicationRequest.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, medicationRequest.getIdPart()),
                        Bundle.HTTPVerb.PUT, medicationRequest, bundle, encounterDetails.getProvenance());
                String uuid = fhirUtils.getUniqueId();
                String url = StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_DISPENSE, Constants.FORWARD_SLASH,
                        Constants.FHIR_BASE_URL, uuid);
                fhirUtils.setBundle(url, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                        Bundle.HTTPVerb.POST, medicationDispense, bundle, encounterDetails.getProvenance());
            }
        });
    }

    /**
     * {@inheritDoc}
     */
    public List<PrescriptionDTO> getDispenseHistory(RequestDTO request) {
        if (Objects.isNull(request.getPatientReference()) ||
                Objects.isNull(request.getPatientVisitId())) {
            throw new SpiceValidation(2003);
        }
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        String dispenseHistoryUrl = String.format(Constants.PRESCRIPTION_DISPENSE_HISTORY,
                ResourceType.Encounter.name().concat(Constants.FORWARD_SLASH).concat(request.getPatientVisitId()));
        Bundle dispenseHistoryBundle = restApiUtil.getBatchRequest(dispenseHistoryUrl);
        dispenseHistoryBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof MedicationDispense medicationDispense) {
                prescriptionDTOList.add(fhirMapper.mapDispensePrescriptionDTO(medicationDispense));
            }
        });
        setMedicationDetails(prescriptionDTOList);
        return prescriptionDTOList;
    }

    /**
     * <p>
     * Gets prescription history of particular patient using patient visit id
     * and patient id.
     * </p>
     *
     * @param request   it contains patient visit id and patient id
     *
     * @return The PrescriptionHistoryDTO entity
     */
    private PrescriptionHistoryDTO getPrescriptionHistoryByVisitId(RequestDTO request) {
        PrescriptionHistoryDTO prescriptionHistoryDTO = new PrescriptionHistoryDTO();
        if (Objects.isNull(request.getPatientReference()) ||
                Objects.isNull(request.getPatientVisitId())) {
            throw new SpiceValidation(2003);
        }
        prescriptionHistoryDTO.setPatientReference(request.getPatientReference());
        prescriptionHistoryDTO.setEncounterId(request.getPatientVisitId());
        Optional<String> ncdMedicalReviewEncounterId = ncdMedicalReviewEncounterResolver.findExistingEncounterId(request.getPatientVisitId());
        if (ncdMedicalReviewEncounterId.isEmpty()) {
            return prescriptionHistoryDTO;
        }
        String encounterId = ncdMedicalReviewEncounterId.get();
        String prescribedHistoryUrl = String.format(Constants.GET_PRESCRIPTION_BY_PATIENT_AND_ENCOUNTER,
                request.getPatientReference());
        Bundle prescribeHistoryBundle = restApiUtil.getBatchRequest(prescribedHistoryUrl);
        List<String> medicationIds = prescribeHistoryBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(MedicationRequest.class::isInstance)
                .map(resource -> resource.getIdPart())
                .collect(Collectors.toList());
        List<PrescriptionDTO> prescriptionDTOList = getPrescriptionHistoryByPrescriptionIds(medicationIds, encounterId);
        setMedicationDetails(prescriptionDTOList);
        prescriptionHistoryDTO.setPrescriptions(prescriptionDTOList);
        return prescriptionHistoryDTO;
    }

    /**
     * <p>
     * This method used to set medication details to appropriate prescriptionDTO entity
     * </p>
     *
     * @param prescriptionDTOList The list of prescriptionDTO entity
     */
    public void setMedicationDetails(List<PrescriptionDTO> prescriptionDTOList) {
        Map<Long, MedicationDTO> map = this.getMedicationDetails(prescriptionDTOList);
        for (PrescriptionDTO prescriptionDTO: prescriptionDTOList) {
            if (StringUtils.isBlank(prescriptionDTO.getMedicationId())) {
                // free-text "other" medicine has no admin-service drugId; nothing to enrich
                continue;
            }
            // "other"/free-text medicine is sent by the client with the sentinel medicationId "-1",
            // which has no admin-service row; skip enrichment instead of failing the whole list.
            MedicationDTO medicationDTO = map.get(Long.valueOf(prescriptionDTO.getMedicationId()));
            if (Objects.nonNull(medicationDTO)) {
                prescriptionDTO.setClassificationName(medicationDTO.getClassificationName());
                prescriptionDTO.setBrandName(medicationDTO.getBrandName());
            }
        }
    }

    /**
     * <p>
     * This method used to get medication details for provided prescriptionDTO list
     * </p>
     *
     * @param prescriptionDTOList The list of prescriptionDTO entity
     */
    public Map<Long, MedicationDTO> getMedicationDetails(List<PrescriptionDTO> prescriptionDTOList) {
        List<Long> medicationIds = prescriptionDTOList.stream()
                .map(PrescriptionDTO::getMedicationId)
                .filter(StringUtils::isNotBlank)
                .map(Long::valueOf)
                .collect(Collectors.toList());
        if (medicationIds.isEmpty()) {
            return Map.of();
        }
        List<MedicationDTO> medicationDTOList = adminServiceApiInterface
                .getAllMedicationByIds(CommonUtil.getAuthToken(), CommonUtil.getClient(), medicationIds);
        return medicationDTOList.stream()
                .collect(Collectors.toMap(
                        MedicationDTO::getId,
                        medicationDTO -> medicationDTO
                ));
    }

    /**
     * {@inheritDoc}
     */
    public Integer getPrescriptionCount(RequestDTO request) {
        request.setIsActive(Boolean.TRUE);
        Bundle bundle = getNcdPrescriptionBundle(request);
        int count = Constants.ZERO;
        for (Bundle.BundleEntryComponent component : bundle.getEntry()) {
            if (component.getResource() instanceof MedicationRequest medicationRequest) {
                if (medicationRequest.hasDispenseRequest() && medicationRequest.getDispenseRequest()
                        .hasValidityPeriod()) {
                    Date endDate = medicationRequest.getDispenseRequest().getValidityPeriod().getEnd();
                    if (endDate != null && (endDate.before(new Date()) || endDate.equals(new Date()))) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    /**
     * <p>
     *   Get patients active prescriptions using given memberId
     * </p>
     *
     * @param memberId member id of the patient
     *
     * @return Bundle which is the result of the operation.
     */
    private Bundle getPrescriptionBundleByMemberId(String memberId) {
        String url = String.format(Constants.ACTIVE_PRESCRIPTION_LIST_USING_RELATED_PERSON,
                FhirConstants.RELATED_PERSON + Constants.FORWARD_SLASH + memberId);
        return restApiUtil.getBatchRequest(url);
    }

    /**
     * {@inheritDoc}
     */
    public List<PrescriptionDTO> getPrescriptionsByMemberId(String memberId) {
        Bundle prescriptionBundle = getPrescriptionBundleByMemberId(memberId);
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        prescriptionBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTO.setPrescriptionId(medicationRequest.getIdPart());
                prescriptionDTOList.add(prescriptionDTO);
            }
        });
        setMedicationDetails(prescriptionDTOList);
        return prescriptionDTOList;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean updatePrescribedFacility(RequestDTO requestDTO) {
        Bundle relatedPersonBundle = restApiUtil.getBatchRequest(String.format(Constants.GET_MEMBER_ID, requestDTO.getMemberId()));
        if (relatedPersonBundle.getEntry().isEmpty()) {
            throw new DataNotAcceptableException(2004);
        }
        RelatedPerson relatedPerson = (RelatedPerson) relatedPersonBundle.getEntry().getFirst().getResource();
        String patientFhirId = relatedPerson.getPatient().getReferenceElement().getIdPart();

        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.COMPLETED);
        serviceRequest.setIntent(ServiceRequest.ServiceRequestIntent.ORDER);
        serviceRequest.getCode().setText(Constants.PRESCRIBED_FACILITY_UPDATE);
        serviceRequest.setSubject(new Reference(String.format(FhirConstants.PATIENT_ID, patientFhirId)));
        serviceRequest.addPerformer(new Reference(String.format(FhirConstants.RELATED_PERSON_ID, requestDTO.getMemberId())));
        serviceRequest.addPerformer(new Reference(String.format(FhirConstants.ORGANIZATION_ID, requestDTO.getHealthFacilityId())));
        serviceRequest.setAuthoredOn(requestDTO.getProvenance().getModifiedDate());

        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String uuid = fhirUtils.getUniqueId();
        fhirUtils.setBundle(
                StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid),
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST, serviceRequest, bundle, requestDTO.getProvenance());
        restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
        return true;
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, List<PrescriptionDTO>> getPrescriptionHistoryByPrescriptions(List<String> prescriptionIds) {
        Map<String, List<PrescriptionDTO>> prescriptionHistoryMap = new HashMap<>();
        Map<String, List<MedicationRequest>> medicationRequestHistories = new HashMap<>();
        Bundle requestBundle = new Bundle();
        requestBundle.setType(Bundle.BundleType.BATCH);

        prescriptionIds.forEach(prescriptionId -> {
            Bundle.BundleEntryRequestComponent requestComponent = new Bundle.BundleEntryRequestComponent()
                    .setMethod(Bundle.HTTPVerb.GET)
                    .setUrl(String.format(Constants.MEDICATION_REQUEST_HISTORY, prescriptionId));
            Bundle.BundleEntryComponent entry = new Bundle.BundleEntryComponent()
                    .setRequest(requestComponent);
            requestBundle.addEntry(entry);
        });
        Bundle historyBundle = restApiUtil.getBundle(requestBundle);
        for (Bundle.BundleEntryComponent component : historyBundle.getEntry()) {
            if (component.getResource() instanceof Bundle bundle) {
                for (Bundle.BundleEntryComponent entryComponent: bundle.getEntry()) {
                    if (entryComponent.getResource() instanceof MedicationRequest medicationRequest
                            && checkIsPrescribed(medicationRequest)) {
                        String medicationRequestId = medicationRequest.getIdPart();

                        if (medicationRequestHistories.containsKey(medicationRequestId)) {
                            medicationRequestHistories.get(medicationRequestId).add(medicationRequest);
                        } else {
                            medicationRequestHistories
                                    .computeIfAbsent(medicationRequest.getIdPart(), k -> new ArrayList<>())
                                    .add(medicationRequest);
                        }
                    }
                }
            }
        }
        medicationRequestHistories.values().forEach(historyEntries ->
                historyEntries.sort(Comparator.comparing(entry ->
                        entry.getMeta().getLastUpdated(), Comparator.reverseOrder()))
        );
        for (Map.Entry<String, List<MedicationRequest>> entry: medicationRequestHistories.entrySet()) {
            prescriptionHistoryMap.put(entry.getKey(), convertToPrescriptionDTO(entry.getValue()));
        }
        return prescriptionHistoryMap;
    }

    /**
     * <p>
     *   Converts Medication request to prescriptionDTO
     * </p>
     *
     * @param medicationRequestList  list of FHIR MedicationRequest entity's
     *
     * @return list of converted PrescriptionDTO
     */
    private List<PrescriptionDTO> convertToPrescriptionDTO(List<MedicationRequest> medicationRequestList) {
        return medicationRequestList.stream()
                .map(fhirMapper::mapPrescriptionDTO)
                .collect(Collectors.toList());
    }
}
