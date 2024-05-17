package com.mdtlabs.coreplatform.fhirmapper.prescription.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Dosage;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.Timing;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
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

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;

/**
 * Implementation of the MedicationRequestService implementation.
 * This class provides methods to handle medical request-related operations.
 *
 * @author Yogeshwaran Mohan created on Apr 17, 2024
 */
@Service
public class PrescriptionRequestServiceImpl implements PrescriptionRequestService {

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

    @Autowired
    PatientService patientService;

    /**
     * Adds list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param prescriptionToSave The list of prescription review DTO containing the data for adding medication-request reference.
     * @param patientReference   patient_res_id from fhir
     * @param encounterDetails   encounter details
     * @param patientId          mobile id
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */

    public ResponseEntity<FhirResponseDTO> createMedicationRequest(List<PrescriptionDTO> prescriptionToSave, String patientReference, EncounterDetailsDTO encounterDetails, Bundle bundle) {
        prescriptionToSave.forEach(prescriptionRequest -> {
            MedicationRequest setMedicationRequest = new MedicationRequest();
            setMedicationRequest.setSubject(new Reference(patientReference));

            String uuid = fhirUtils.getUniqueId();
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL, uuid);
            setMedicationRequest.setEncounter(new Reference(encounterDetails.getId()));
            MedicationRequest medicationRequest = fhirAssessmentMapper.mapMedicationRequest(prescriptionRequest, setMedicationRequest);
            fhirUtils.setBundle(url, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                    Bundle.HTTPVerb.POST, medicationRequest, bundle, encounterDetails.getProvenance());
        });
        return restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }

    /**
     * returns list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param requestDTO The request review DTO containing the data for adding medication-request reference.
     * @return List<PrescriptionRequestDTO> which is the result of the operation.
     */
    @Override
    public PrescriptionRequestDTO getPrescriptionRequest(RequestDTO requestDTO) {
        Bundle bundle = new Bundle();
        Bundle prescriptionBundle = getPrescriptionBundle(requestDTO);
        if (prescriptionBundle.getEntry().isEmpty()) {
            Map<String, Date> latestPrescribedDate = getLatestPrescribedDate(requestDTO);
            bundle = getAuthoredOnDate(latestPrescribedDate,requestDTO.getPatientReference());
        } else {
            bundle = prescriptionBundle;
        }
        PrescriptionRequestDTO PrescriptionRequestDTO = new PrescriptionRequestDTO();
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof MedicationRequest medicationRequest) {
                PrescriptionRequestDTO.setPatientReference(medicationRequest.getSubject().getReferenceElement().getIdPart());
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTOList.add(prescriptionDTO);
            }
        });
        PrescriptionRequestDTO.setPrescription(prescriptionDTOList);
        return PrescriptionRequestDTO;
    }

    /**
     * returns Map of latest prescribed date
     * This method constructs a resource based on prescription
     *
     * @param requestDTO The request DTO containing the data for adding medication-request reference.
     * @return bundle which is the result of the operation.
     */
    @Override
    public Map<String, Date> getLatestPrescribedDate(RequestDTO requestDTO) {
        Map<String, Date> latestPrescribedDate = new HashMap<>();
        Bundle getLatestPrescriptionDate = getLatestDate(requestDTO);
        Resource resource = null;
        if(null != getLatestPrescriptionDate.getEntry()) {
            resource = getLatestPrescriptionDate.getEntry().getFirst().getResource();
        }

        if (Objects.nonNull(resource) && resource instanceof MedicationRequest medicationRequest) {
            latestPrescribedDate.put(Constants.LATEST_PRESCRIBED_DATE, medicationRequest.getDispenseRequest().getValidityPeriod().getStart());
        }
        return latestPrescribedDate;
    }



    /**
     * Updates a single  medicationRequest resource
     * This method constructs  resource based on prescription
     *
     * @param prescriptionRequestDTO The prescription review DTO containing the data for adding medication-request reference.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @Override
    public Map<String, String> createOrUpdateMedicationRequest(PrescriptionRequestDTO prescriptionRequestDTO) {
        List<PrescriptionDTO> prescriptionToSave = new ArrayList<>();
        Map<String, PrescriptionDTO> prescriptionToUpdate = new HashMap<>();

        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        if (Objects.isNull(prescriptionRequestDTO.getPatientReference())) {
            Map<String, String> patientRefDetails = patientService.createPatient(prescriptionRequestDTO.getPatientId(),
                    bundle, prescriptionRequestDTO.getEncounter().getProvenance());
                    prescriptionRequestDTO.setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
        } else {
            prescriptionRequestDTO.setPatientReference(StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT, Constants.FORWARD_SLASH, prescriptionRequestDTO.getPatientReference()));
        }
        prescriptionRequestDTO.getPrescription().forEach(prescriptionDTO -> {
            if (Objects.isNull(prescriptionDTO.getPrescriptionId())) {
                prescriptionToSave.add(prescriptionDTO);
            } else if (Objects.nonNull(prescriptionDTO.getPrescriptionId())) {
                prescriptionToUpdate.put(prescriptionDTO.getPrescriptionId(), prescriptionDTO);
            }
        });
        createEncounter(prescriptionRequestDTO, bundle);
        if (Objects.nonNull(prescriptionToUpdate) && !prescriptionToUpdate.isEmpty()) {
            updateMedicationRequest(prescriptionToUpdate, prescriptionRequestDTO.getPatientReference(), prescriptionRequestDTO.getEncounter(), bundle);
        }
        if (Objects.nonNull(prescriptionToSave) && !prescriptionToSave.isEmpty()) {
            createMedicationRequest(prescriptionToSave, prescriptionRequestDTO.getPatientReference(), prescriptionRequestDTO.getEncounter(), bundle);
        }
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, String> response = new HashMap<>();
        Map<String, List<String>> fhirResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.put(Constants.KEY_ENCOUNTER_ID, !Objects.isNull(fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER))
                    && !fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER).isEmpty()
                    ? fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER).getFirst()
                    : null);
        response.put(Constants.KEY_PATIENT_REFERENCE, fhirUtils.getIdFromResourceUrl(prescriptionRequestDTO.getEncounter().getPatientReference()));
        return response;
    }

    /**
     * Creates an Encounter.
     * 
     * @param prescriptionRequestDTO request dto
     * @param bundle bundle object
     */
    private void createEncounter(PrescriptionRequestDTO prescriptionRequestDTO, Bundle bundle) {
        if (StringUtils.isEmpty(prescriptionRequestDTO.getEncounter().getId())) {
            String uuid = fhirUtils.getUniqueId();
            String url = StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL, uuid);
            Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(), prescriptionRequestDTO.getEncounter(), Constants.FHIR_RESOURCE_MEDICATION_REQUEST);
            fhirUtils.setBundle(url, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid), Bundle.HTTPVerb.POST, encounter, bundle, prescriptionRequestDTO.getEncounter().getProvenance());
            prescriptionRequestDTO.getEncounter().setId(url);
        } else {
            IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
            Bundle encounterBundle = client.search().forResource(Encounter.class).where(Encounter.RES_ID.exactly().code(prescriptionRequestDTO.getEncounter().getId())).returnBundle(Bundle.class).execute();
            Encounter encounter = null;
            String id = null;
            if (!Objects.isNull(encounterBundle) && !encounterBundle.getEntry().isEmpty()) {
                encounter = (Encounter) encounterBundle.getEntry().getFirst().getResource();
                if (!encounter.getIdentifier().stream().anyMatch(identifier ->  Objects.equals(identifier.getValue(), Constants.PRESCRIPTION_IDENTIFIER_VALUE))) {
                    encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.PRESCRIPTION_IDENTIFIER_VALUE);
                    id = fhirUtils.getIdFromHistoryUrl(encounter.getId());
                    fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.FORWARD_SLASH, id),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, id),
                        Bundle.HTTPVerb.PUT, encounter, bundle, prescriptionRequestDTO.getEncounter().getProvenance());
                }
                prescriptionRequestDTO.getEncounter().setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER, Constants.FORWARD_SLASH, id));
            }
        }
    }

    /**
     * Adds list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param prescriptionToUpdate The list of prescription review DTO containing the data for adding medication-request reference.
     * @param patientReference patient_res_id from fhir
     * @param encounterDetails encounter details
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */

    private void updateMedicationRequest(Map<String, PrescriptionDTO> prescriptionToUpdate, String patientReference, EncounterDetailsDTO encounterDetails, Bundle bundle) {
        Bundle bundleRequest  = getMedicationRequestById(patientReference, prescriptionToUpdate.keySet());

        bundleRequest.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof MedicationRequest) {
                MedicationRequest medicationRequest = (MedicationRequest) resource.getResource();
                PrescriptionDTO prescription = prescriptionToUpdate.get(medicationRequest.getIdPart());
                List<Dosage> dosages = new ArrayList<>();
                Dosage existingDosage = medicationRequest.getDosageInstructionFirstRep();
                Timing timing = existingDosage.getTiming();
                medicationRequest.setEncounter(new Reference(encounterDetails.getId()));
                updateMedicationRequest(medicationRequest, prescription, timing, existingDosage, dosages);
                fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.FORWARD_SLASH, medicationRequest.getIdPart()),
                            StringUtil.concatString(Constants.FHIR_BASE_URL, medicationRequest.getIdPart()),
                            Bundle.HTTPVerb.PUT, medicationRequest, bundle, encounterDetails.getProvenance());
            }
        });
    }

    /**
     * updates prescriptionDTO in medicationRequest resource
     * This method constructs resource based on prescription
     *
     * @param medicationRequest Medication request resource for updating all the values to resource
     * @param prescriptionDTO   Prescription DTO for getting medication request values from prescription
     * @param timing            Timing class for setting the timing class from medication
     * @param existingDosage    setting the existing dosage from prescription
     * @param dosages           setting new dosages from existing dosages
     */
    private void updateMedicationRequest(MedicationRequest medicationRequest, PrescriptionDTO prescriptionDTO, Timing timing, Dosage existingDosage, List<Dosage> dosages) {
        if (prescriptionDTO.getFrequency() != Constants.ZERO) {
            timing.getRepeat().setFrequency(prescriptionDTO.getFrequency());
        }
        if (Objects.nonNull(prescriptionDTO.getPrescribedDays())) {
            timing.getRepeat().setPeriod(prescriptionDTO.getPrescribedDays());
        }
        if (Objects.nonNull(prescriptionDTO.getForm()) && Objects.nonNull(prescriptionDTO.getDosage())) {
            List<Dosage.DosageDoseAndRateComponent> dosageDoseAndRateComponents = new ArrayList<>();
            Dosage.DosageDoseAndRateComponent doseAndRateComponent = existingDosage.getDoseAndRateFirstRep();
            doseAndRateComponent.getDoseQuantity().setValue(prescriptionDTO.getDosage());
            doseAndRateComponent.getDoseQuantity().setCode(prescriptionDTO.getForm());
            dosageDoseAndRateComponents.add(doseAndRateComponent);
            existingDosage.setDoseAndRate(dosageDoseAndRateComponents);
        }
        if (prescriptionDTO.isHistory()) {
            medicationRequest.setStatus(MedicationRequest.MedicationRequestStatus.COMPLETED);
        }
        existingDosage.setTiming(timing);
        dosages.add(existingDosage);
        medicationRequest.setDosageInstruction(dosages);
    }

    /**
     * returns bundle of medicationRequest resource
     * This method constructs a resource based on prescription
     *
     * @param latestPrescribedDate The Map containing the data for adding medication-request reference.
     * @param patientReference Patient ResID from database
     * @return bundle which is the result of the operation.
     */
    private Bundle getAuthoredOnDate(Map<String, Date> latestPrescribedDate, String patientReference) {
        Bundle bundle = new Bundle();
        List<String> medicationStatus = new ArrayList<>();
        medicationStatus.add(Constants.ACTIVE);
        medicationStatus.add(Constants.COMPLETED_SMALLER_CASE);
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        IQuery<IBaseBundle> query = client.search().forResource(MedicationRequest.class)
                .where(MedicationRequest.AUTHOREDON.afterOrEquals().day(latestPrescribedDate.get(Constants.LATEST_PRESCRIBED_DATE)));
                query.and(MedicationRequest.STATUS.exactly().codes(medicationStatus));
                query.and(MedicationRequest.PATIENT.hasId(patientReference));
        bundle = query.returnBundle(Bundle.class).execute();
        return bundle;
    }

    /**
     * returns bundle of latest prescribed date
     * This method constructs a resource based on prescription
     *
     * @param requestDTO The request DTO containing the data for adding medication-request reference.
     * @return bundle which is the result of the operation.
     */
    private Bundle getLatestDate(RequestDTO requestDTO) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        List<String> medicationStatus = new ArrayList<>();
        medicationStatus.add(Constants.ACTIVE);
        medicationStatus.add(Constants.COMPLETED_SMALLER_CASE);
        IQuery<IBaseBundle> query = client.search().forResource(MedicationRequest.class)
                .where(MedicationRequest.SUBJECT.hasId(requestDTO.getPatientReference()));

            query.and(MedicationRequest.STATUS.exactly().codes(medicationStatus));


        if (null != requestDTO.getType()) {
            query.and(MedicationRequest.IDENTIFIER.exactly().code(requestDTO.getType()));
        }
        return query.sort().descending(MedicationRequest.RES_ID).count(Constants.ONE).returnBundle(Bundle.class).execute();
    }


    /**
     * returns bundle of  medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param requestDTO The prescription review DTO containing the data for adding medication-request reference.
     * @return Bundle which is the result of the operation.
     */
    private Bundle getPrescriptionBundle(RequestDTO requestDTO) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());

        IQuery<IBaseBundle> query = client.search().forResource(MedicationRequest.class)
                .where(MedicationRequest.SUBJECT.hasId(requestDTO.getPatientReference()));

        if (requestDTO.getIsHistory()) {
            query.and(MedicationRequest.STATUS.exactly().code(Constants.ACTIVE));
        } else {
            query.and(MedicationRequest.STATUS.exactly().code(Constants.COMPLETED_SMALLER_CASE));
        }
        return query.returnBundle(Bundle.class).execute();
    }


    /**
     * Get Patient by Identifier without offset
     *
     * @param patientReference   String
     * @param prescriptionResIds
     * @return Bundle
     */
    private Bundle getMedicationRequestById(String patientReference, Set<String> prescriptionResIds) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        List<String> status = new ArrayList<>();
        status.add(Constants.ACTIVE);
        status.add(Constants.COMPLETED_SMALLER_CASE);
        return client.search()
                .forResource(MedicationRequest.class)
                .where(MedicationRequest.SUBJECT.hasId(patientReference))
                .and(MedicationRequest.STATUS.exactly().codes(status))
                .and(MedicationRequest.RES_ID.exactly().codes(prescriptionResIds))
                .returnBundle(Bundle.class)
                .sort().ascending(org.hl7.fhir.r4.model.Patient.RES_ID)
                .execute();
    }

    /**
     * Gets encounter of patient.
     * 
     * @param request
     * @return List<Map<String, Object>>
     */
    private List<Map<String, Object>> getEncounters(MedicalReviewRequestDTO request) {
        if (!Objects.isNull(request.getPatientReference())) {
            throw new SpiceValidation(2002);
        }
        List<Map<String, Object>> encounterList = new ArrayList<>();
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundle = client.search().byUrl(String.format(Constants.PRESCRIPTION_ENCOUNTER_QUERY, request.getPatientReference(), Constants.PRESCRIPTION_IDENTIFIER_VALUE)).returnBundle(Bundle.class).execute();
        if (!Objects.isNull(bundle.getEntry()) && !bundle.getEntry().isEmpty()) {
            bundle.getEntry().stream().forEach(resource -> {
                Encounter encounter = (Encounter) resource.getResource();
                encounterList.add(Map.of(Constants.KEY_ENCOUNTER_ID, encounter.getId(), Constants.KEY_PRESCRIBED_DATE, encounter.getPeriod().getStart()));
            });
        }
        return encounterList;
    }

    /**
     * {@inheritDoc}
     */
    public PrescriptionHistoryDTO getPrescribedDates(MedicalReviewRequestDTO request) {  
        PrescriptionHistoryDTO prescriptionHistory = new PrescriptionHistoryDTO();
        if (request.isLatestRequired() && Objects.isNull(request.getEncounterId())) {
            List<Map<String, Object>> prescribedDates =  getEncounters(request);
            if (prescribedDates.isEmpty()) {
                return prescriptionHistory;
            } else {
                prescriptionHistory.setPrescribedDates(prescribedDates);
                request.setEncounterId(prescribedDates.get(0).get(Constants.KEY_ENCOUNTER_ID).toString());
            }
        } 
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundle = client.search().byUrl(String.format(Constants.PRESCRIPTION_HISTORY_QUERY, request.getEncounterId())).returnBundle(Bundle.class).execute();
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        if(!Objects.isNull(bundle) && !bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(resource -> {
                MedicationRequest medicationRequest = (MedicationRequest) resource.getResource();
                PrescriptionRequestDTO prescriptionRequestDTO = new PrescriptionRequestDTO();
                prescriptionRequestDTO.setPatientReference(medicationRequest.getSubject().getReferenceElement().getIdPart());
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTOList.add(prescriptionDTO);
            });
            prescriptionHistory.setPrescription(prescriptionDTOList);
        }
        return prescriptionHistory;
    }

    /**
     * {@inheritDoc}
     */
    public List<PrescriptionDTO> getPrescriptionHistory(RequestDTO request) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundle = client.search().byUrl(String.format(Constants.MEDICATION_REQUEST_HISTORY, request.getPrescriptionId())).returnBundle(Bundle.class).execute();
        List<PrescriptionDTO> prescriptionDTOList = new ArrayList<>();
        if(!Objects.isNull(bundle) && !bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(resource -> {
                MedicationRequest medicationRequest = (MedicationRequest) resource.getResource();
                PrescriptionRequestDTO prescriptionRequestDTO = new PrescriptionRequestDTO();
                prescriptionRequestDTO.setPatientReference(medicationRequest.getSubject().getReferenceElement().getIdPart());
                PrescriptionDTO prescriptionDTO = fhirMapper.mapPrescriptionDTO(medicationRequest);
                prescriptionDTOList.add(prescriptionDTO);
            });
        }
        return prescriptionDTOList;
    }
}
