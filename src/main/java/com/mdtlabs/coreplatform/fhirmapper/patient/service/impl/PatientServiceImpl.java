package com.mdtlabs.coreplatform.fhirmapper.patient.service.impl;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.message.SuccessCode;
import com.mdtlabs.coreplatform.fhirmapper.message.SuccessResponse;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Patient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.mdtlabs.coreplatform.fhirmapper.common.Constants.FHIR_RESOURCE_PATIENT;

/**
 * <p>
 * This class is a service class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nanthinee sugumar created on Feb 28, 2024
 */
@Service
public class PatientServiceImpl implements PatientService {

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Autowired
    private FhirMapper fhirMapper;

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private RestApiUtil restApiUtil;

    /**
     * Get PatientList
     *
     * @param patientRequestDTO patientRequestDTO
     * @return patientDTO Object
     */

    public SuccessResponse<PatientDTO> getPatientList(PatientRequestDTO patientRequestDTO) {
        RestTemplate restTemplate = new RestTemplate();
        String url = fhirServerUrl + Constants.BACK_SLASH + FHIR_RESOURCE_PATIENT;

        if (!Objects.isNull(patientRequestDTO.getSiteId())) {
            url = url + "?_has:Encounter:subject:service-provider=" + patientRequestDTO.getSiteId();
        }

        if (!Objects.isNull(patientRequestDTO.getName())) {
            url = url + "&_name=" + patientRequestDTO.getName();
        }

        if (!Objects.isNull(patientRequestDTO.getId())) {
            url = url + "&_id=" + patientRequestDTO.getId();
        }

        if (!Objects.isNull(patientRequestDTO.getStatus())) {
            url = url + "&_has:Encounter:subject:status=" + patientRequestDTO.getStatus();
        }

        if (!Objects.isNull(patientRequestDTO.getPage())) {
            url = url + "&_count=" + patientRequestDTO.getPage();
        }

        if (!Objects.isNull(patientRequestDTO.getVillageId())) {
            url = url + "&identifier=" + patientRequestDTO.getVillageId();
        }

        if (!Objects.isNull(patientRequestDTO.getOffset())) {
            url = url + "&_getpagesoffset=" + patientRequestDTO.getOffset();
        }

        ResponseEntity<String> responseEntity = restTemplate.getForEntity(url, String.class);
        Map<String, Object> bundleMap = new HashMap<>();
        List<PatientDTO> patientDTOs = new ArrayList<>();
        Long totalCount = null;

        try {
            bundleMap = new ObjectMapper().readValue(responseEntity.getBody(), Map.class);
            totalCount = Long.parseLong(bundleMap.get("total").toString());
            List<Map<String, Object>> responseList = (List<Map<String, Object>>) bundleMap.get("entry");

            if (!Objects.isNull(responseList)) {

                for (Map<String, Object> entry : responseList) {
                    PatientDTO patientDTO = new PatientDTO();
                    Map<String, Object> resource = (Map<String, Object>) entry.get("resource");
                    List<Map<String, String>> nameList = (List<Map<String, String>>) resource.get("name");
                    List<Map<String, Object>> addressList = (List<Map<String, Object>>) resource.get("address");
                    patientDTO.setGender(Objects.isNull(resource.get("gender")) ? null : resource.get("gender").toString());
                    patientDTO.setName(!Objects.isNull(nameList) && !Objects.isNull(nameList.get(0)) ? nameList.get(0).get("text") : null);
                    patientDTO.setVillage(!Objects.isNull(addressList) && !Objects.isNull(addressList.get(0)) ? (String) addressList.get(0).get("city") : null);
                    patientDTO.setId(Objects.isNull(resource.get("id")) ? null : resource.get("id").toString());
                    patientDTOs.add(patientDTO);
                }
            }

        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
        return new SuccessResponse<>(SuccessCode.HEALTH_CHECK, patientDTOs, totalCount, HttpStatus.OK);
    }


    /**
     * Search Patient
     *
     * @param patientRequestDTO patientRequestDTO
     * @return PatientRequest Object
     */
    @Override
    public PatientRequestDTO searchPatient(PatientRequestDTO patientRequestDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle groupValue = getPatientByNameAndPhoneNumber(patientRequestDTO);
        groupValue.getEntry().forEach(entry -> {
            List<PatientDTO> patient = (List<PatientDTO>) entry.getResource();
            patient = fhirMapper.mapGroupResourceIntoPatients(bundle);
        });
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        return !Objects.isNull(response.get(Constants.FHIR_RESOURCE_RELEATEDPERSON)) ? patientRequestDTO : null;
    }

    /**
     * Get Patient by name, phoneNumber and patientId
     *
     * @param request patient
     * @return Bundle Object
     */
    public Bundle getPatientByNameAndPhoneNumber(@RequestBody PatientRequestDTO request) {

        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        String nameQuery = request.getName().substring(0, Math.min(request.getName().length(), 3));

        return client.search()
                .forResource(Patient.class)
                .where(Patient.NAME.matches().value(nameQuery))
                .and(Patient.TELECOM.hasSystemWithAnyCode(request.getPhoneNumber()))
                .where(Patient.IDENTIFIER.exactly().systemAndCode(request.getIdSystem(), request.getIdCode()))
                .returnBundle(Bundle.class)
                .execute();

    }
}
