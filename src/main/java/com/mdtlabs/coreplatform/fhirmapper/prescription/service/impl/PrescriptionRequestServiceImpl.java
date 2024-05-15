package com.mdtlabs.coreplatform.fhirmapper.prescription.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Dosage;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.Timing;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.message.SuccessCode;
import com.mdtlabs.coreplatform.commonservice.common.message.SuccessResponse;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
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

    public ResponseEntity<FhirResponseDTO> createMedicationRequest(List<PrescriptionDTO> prescriptionToSave, String patientReference, EncounterDetailsDTO encounterDetails, String patientId) {

        Bundle bundle = new Bundle();
        PrescriptionRequestDTO prescriptionRequestDTO = new PrescriptionRequestDTO();
        prescriptionRequestDTO.setPrescription(prescriptionToSave);
        prescriptionRequestDTO.setPatientReference(patientReference);
        if (Objects.isNull(patientReference)) {
            Map<String, String> patientRefDetails = patientService.createPatient(patientId, bundle, encounterDetails.getProvenance());
            prescriptionRequestDTO.setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            prescriptionRequestDTO.setPatientReference(patientRefDetails.get(String.valueOf(ResourceType.Patient)));
        } else {
            prescriptionRequestDTO.setPatientReference(StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, prescriptionRequestDTO.getPatientReference()));
        }

        prescriptionRequestDTO.getPrescription().forEach(prescriptionRequest -> {
            MedicationRequest setMedicationRequest = new MedicationRequest();
            setMedicationRequest.setSubject(new Reference(prescriptionRequestDTO.getPatientReference()));
            String uuidMedicationRequest = fhirUtils.getUniqueId();
            String uuid = fhirUtils.getUniqueId();
            MedicationRequest medicationRequest = fhirAssessmentMapper.mapMedicationRequest(prescriptionRequest, setMedicationRequest);
            setEncounter(encounterDetails, uuid, bundle);
            fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.MedicationRequest), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuidMedicationRequest), StringUtil.concatString(Constants.FHIR_BASE_URL, uuidMedicationRequest), Bundle.HTTPVerb.POST, medicationRequest, bundle, encounterDetails.getProvenance());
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
    public void createOrUpdateMedicationRequest(PrescriptionRequestDTO prescriptionRequestDTO) {
        List<PrescriptionDTO> prescriptionToSave = new ArrayList<>();
        List<PrescriptionDTO> prescriptionToUpdate = new ArrayList<>();
        prescriptionRequestDTO.getPrescription().forEach(prescriptionDTO -> {
            if (Objects.isNull(prescriptionDTO.getMedicationId())) {
                prescriptionToSave.add(prescriptionDTO);
            } else if (Objects.nonNull(prescriptionDTO.getMedicationId())) {
                prescriptionToUpdate.add(prescriptionDTO);
            }
        });
        if (Objects.nonNull(prescriptionToUpdate) && !prescriptionToUpdate.isEmpty()) {
            UpdateMedicationRequest(prescriptionToUpdate, prescriptionRequestDTO.getPatientReference(), prescriptionRequestDTO.getEncounter());
        }
        if (Objects.nonNull(prescriptionToSave) && !prescriptionToSave.isEmpty()) {
            createMedicationRequest(prescriptionToSave, prescriptionRequestDTO.getPatientReference(), prescriptionRequestDTO.getEncounter(), prescriptionRequestDTO.getPatientId());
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

    private ResponseEntity<FhirResponseDTO> UpdateMedicationRequest(List<PrescriptionDTO> prescriptionToUpdate, String patientReference, EncounterDetailsDTO encounterDetails) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle bundleRequest = new Bundle();

        List<String> prescriptionResIds = prescriptionToUpdate.stream().map(PrescriptionDTO::getMedicationId).toList();
        bundleRequest = getMedicationRequestById(patientReference, prescriptionResIds);
        bundleRequest.getEntry().forEach(bundleEntryComponent -> {
            if (bundleEntryComponent.getResource() instanceof MedicationRequest medicationRequest) {

                prescriptionToUpdate.forEach(prescriptionDTO -> {
                    if (prescriptionDTO.getMedicationId().equals(medicationRequest.getIdPart())) {
                        List<Dosage> dosages = new ArrayList<>();
                        Dosage existingDosage = medicationRequest.getDosageInstructionFirstRep();
                        Timing timing = existingDosage.getTiming();
                        updateMedicationRequest(medicationRequest, prescriptionDTO, timing, existingDosage, dosages);
                        setEncounter(encounterDetails, bundleEntryComponent.getResource().getIdPart(), bundle);
                    }
                });

                String url = StringUtil.concatString(String.valueOf(ResourceType.MedicationRequest), Constants.FORWARD_SLASH, bundleEntryComponent.getResource().getIdPart());
                fhirUtils.setBundle(url, Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT, medicationRequest, bundle, encounterDetails.getProvenance());
            }

        });
        return bundle != null ? restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle)) : null;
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
    private static void updateMedicationRequest(MedicationRequest medicationRequest, PrescriptionDTO prescriptionDTO, Timing timing, Dosage existingDosage, List<Dosage> dosages) {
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
     * Setting encounter details from prescription
     * This method constructs encounter resource based on Saving resource to database
     */
    private void setEncounter(EncounterDetailsDTO encounterDetails, String uuidMedicationRequest, Bundle bundle) {
        Encounter encounter = fhirAssessmentMapper.setEncounter(new Encounter(), encounterDetails, String.valueOf(ResourceType.MedicationRequest));
        String encounterReference = StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuidMedicationRequest);
        fhirUtils.setBundle(encounterReference, StringUtil.concatString(Constants.FHIR_BASE_URL, uuidMedicationRequest), Bundle.HTTPVerb.POST, encounter, bundle, encounterDetails.getProvenance());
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
    private Bundle getMedicationRequestById(String patientReference, List<String> prescriptionResIds) {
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

}
