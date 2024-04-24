package com.mdtlabs.coreplatform.fhirmapper.prescription.service.impl;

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
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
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
     * @param prescriptionRequestDTO The prescription review DTO containing the data for adding medication-request reference.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @Override
    public ResponseEntity<FhirResponseDTO> createMedicationRequest(PrescriptionRequestDTO prescriptionRequestDTO) {

        Bundle bundle = new Bundle();
        if (Objects.isNull(prescriptionRequestDTO.getPatientReference())) {
            Map<String, String> patientRefDetails = patientService.createPatient(prescriptionRequestDTO.getPatientId(),
                    bundle, prescriptionRequestDTO.getProvenance());
            prescriptionRequestDTO.setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            prescriptionRequestDTO.setPatientReference(patientRefDetails.get(Constants.FHIR_RESOURCE_PATIENT));
        } else {
            prescriptionRequestDTO.setPatientReference(StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT,
                    Constants.FORWARD_SLASH,
                    prescriptionRequestDTO.getPatientReference()));
        }
        MedicationRequest setMedicationRequest = new MedicationRequest();
        setMedicationRequest.setSubject(new Reference(prescriptionRequestDTO.getPatientReference()));
        prescriptionRequestDTO.getPrescription().forEach(prescriptionRequest -> {
            String uuidMedicationRequest = fhirUtils.getUniqueId();
            MedicationRequest medicationRequest = fhirAssessmentMapper.mapMedicationRequest(prescriptionRequest, setMedicationRequest);
            fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST,
                            Constants.FORWARD_SLASH,
                            Constants.FHIR_BASE_URL,
                            uuidMedicationRequest),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, uuidMedicationRequest),
                    Bundle.HTTPVerb.POST, medicationRequest, bundle, prescriptionRequestDTO.getProvenance());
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
        if (prescriptionBundle.getTotal() == Constants.ZERO) {
            Map<String, Date> latestPrescribedDate = getLatestPrescribedDate(requestDTO);
            bundle = getAuthoredOnDate(latestPrescribedDate);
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

        if (resource instanceof MedicationRequest medicationRequest) {
            latestPrescribedDate.put(Constants.LATEST_PRESCRIBED_DATE, medicationRequest.getDispenseRequest().getValidityPeriod().getStart());
        }
        return latestPrescribedDate;
    }

    /**
     * returns bundle of medicationRequest resource
     * This method constructs a resource based on prescription
     *
     * @param latestPrescribedDate The Map containing the data for adding medication-request reference.
     * @return bundle which is the result of the operation.
     */
    private Bundle getAuthoredOnDate(Map<String, Date> latestPrescribedDate) {
        Bundle bundle = new Bundle();
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        IQuery<IBaseBundle> query = client.search().forResource(MedicationRequest.class)
                .where(MedicationRequest.AUTHOREDON.afterOrEquals().day(latestPrescribedDate.get(Constants.LATEST_PRESCRIBED_DATE)));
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

        IQuery<IBaseBundle> query = client.search().forResource(MedicationRequest.class)
                .where(MedicationRequest.SUBJECT.hasId(requestDTO.getPatientReference()));

        if (requestDTO.getIsHistory()) {
            query.and(MedicationRequest.STATUS.exactly().code(Constants.ACTIVE));
        } else {
            query.and(MedicationRequest.STATUS.exactly().code(Constants.COMPLETED_SMALLER_CASE));
        }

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

}
