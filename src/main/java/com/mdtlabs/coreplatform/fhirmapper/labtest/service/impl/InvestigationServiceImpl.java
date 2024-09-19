package com.mdtlabs.coreplatform.fhirmapper.labtest.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Practitioner;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Range;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.Code;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestResultDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.labtest.service.InvestigationService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

/**
 * <p>
 *  This is an Implementation of InvestigationService class.
 *  This class provides methods to handle investigation request-related operations
 * </p>
 *
 * @author Jaganathan R created on Jul 30, 2024.
 */
@Service
public class InvestigationServiceImpl implements InvestigationService {

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    private PatientService patientService;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Autowired
    private RestApiUtil restApiUtil;

    @Autowired
    private AdminServiceApiInterface adminServiceApiInterface;

    /**
     * Creates an Encounter.
     *
     * @param encounterDetails Encounter Details dto
     * @param bundle           bundle object
     */
    private void createEncounter(EncounterDetailsDTO encounterDetails, Bundle bundle) {
        encounterDetails.setLabTest(Boolean.TRUE);
        if (StringUtils.isEmpty(encounterDetails.getId())) {
            encounterDetails.setStartTime(new Date());
            encounterDetails.setEndTime(new Date());
            encounterDetails.setId(fhirAssessmentMapper.createEncounter(encounterDetails, bundle,
                    null, null));
        } else {
            encounterDetails.setStartTime(null);
            encounterDetails.setEndTime(new Date());
            fhirAssessmentMapper.updateEncounter(encounterDetails, bundle, null, null);
            encounterDetails.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                    Constants.FORWARD_SLASH, encounterDetails.getId()));
        }
    }


    /**
     * <p>
     *   This method is used to create a create labTest object.
     * </p>
     *
     * @param labTestRequest investigation details
     * @return response
     */
    @Override
    public Map<String, String> createOrUpdateInvestigation(LabTestRequestDTO labTestRequest) {
        List<LabTestDTO> labTests = Objects.nonNull(labTestRequest.getLabTests()) ?
                labTestRequest.getLabTests() : new ArrayList<>();
        if (labTests.isEmpty()) {
            throw new DataNotAcceptableException(1014);
        }
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        patientService.setPatientReferenceInEncounterDetails(labTestRequest.getEncounter(), bundle);
        createEncounter(labTestRequest.getEncounter(), bundle);
        String encounterId = labTestRequest.getEncounter().getId();
        Map<String, String> response = new HashMap<>();
        for (LabTestDTO labTest : labTests) {
            labTest.setPatientId(labTestRequest.getEncounter().getPatientReference());
            bundle = Objects.isNull(labTest.getId())
                    ? createInvestigation(labTest, bundle,
                    labTestRequest.getEncounter().getProvenance(), encounterId, response)
                    : updateInvestigationRequest(labTest, bundle,
                    encounterId, labTestRequest.getEncounter().getProvenance(), response);
        }
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirUtils.getFhirBaseUrl(),
                restApiUtil.constructRequestEntity(bundle));
        Map<String, List<String>> fhirResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        return mapResponseDetails(fhirResponse, response, encounterId, labTestRequest.getEncounter().getPatientId());
    }

    /**
     * <p>
     *  To create the investigation details.
     * </p>
     *
     * @param labTest investigation details
     * @param bundle the bundle details
     * @param provenanceDTO provenance details
     * @param encounterId encounter id
     * @param response response object reference
     * @return response of the given investigation details
     */
    private Bundle createInvestigation(LabTestDTO labTest, Bundle bundle, ProvenanceDTO provenanceDTO,
                                                    String encounterId, Map<String, String> response) {
        String uuid = fhirUtils.getUniqueId();
            String id = StringUtil.concatString( Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT,
                    Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
            DiagnosticReport diagnosticReport = mapDiagnosticReport(labTest, encounterId);
            fhirUtils.setBundle(id, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                    Bundle.HTTPVerb.POST, diagnosticReport, bundle, provenanceDTO);
            if (Objects.nonNull(labTest.getLabTestResults())) {
                for (LabTestResultDTO labTestResult : labTest.getLabTestResults()) {
                    String observationId  = createObservation(labTestResult, encounterId,
                            provenanceDTO, labTest.getPatientId(), bundle);
                    DateTimeType effectiveTime = new DateTimeType(labTestResult.getTestedOn());
                    diagnosticReport.setEffective(effectiveTime);
                    diagnosticReport.addResult(new Reference(observationId));
                    labTestResult.setId(observationId);
                }
            }
            return bundle;
        }

    /**
     *
     * To form the response of the given investigation details.
     *
     * @param fhirResponse response from the restApi to fhirServer.
     * @param response response of the details
     * @param encounterId encounter id
     * @param patientId patient id
     * @return response of the details.
     */
    private Map<String, String> mapResponseDetails(Map<String, List<String>> fhirResponse,
                                                   Map<String, String> response, String encounterId, String patientId) {
        response.put(Constants.KEY_ENCOUNTER_ID, !Objects.isNull(fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER))
                && !fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER).isEmpty()
                ? fhirResponse.get(Constants.FHIR_RESOURCE_ENCOUNTER).getFirst()
                : fhirUtils.getIdFromReference(encounterId));
        response.put(Constants.KEY_PATIENT_REFERENCE, !Objects.isNull(fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT))
                && !fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).isEmpty()
                ? fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).getFirst()
                : fhirUtils.getIdFromReference(patientId));
        return response;
    }

    /**
     * {@inheritDoc}
     *
     */
    @Override
    public Bundle updateInvestigationRequest(LabTestDTO labTestDTO, Bundle bundle, String encounterId,
                                             ProvenanceDTO provenance, Map<String, String> response){
        Bundle diagnosticReportBundle = restApiUtil.getBatchRequest(String.format(Constants.DIAGNOSTIC_REPORT_QUERY,
                labTestDTO.getId()));
        DiagnosticReport diagnosticReport = (DiagnosticReport) diagnosticReportBundle.getEntryFirstRep().getResource();
        diagnosticReport.setSubject(new Reference(labTestDTO.getPatientId()));
        diagnosticReport.setEncounter(new Reference(encounterId));
        if (Objects.nonNull(labTestDTO.getLabTestResults()) && !labTestDTO.getLabTestResults().isEmpty()) {
            labTestDTO.getLabTestResults().forEach(labTestResultDTO -> {
                String observationId = createObservation(labTestResultDTO, encounterId, provenance,
                        labTestDTO.getPatientId(), bundle);
                DateTimeType effectiveTime = new DateTimeType(labTestDTO.getTestedOn());
                diagnosticReport.setEffective(effectiveTime);
                diagnosticReport.addResult(new Reference(observationId));
            });
        }
        fhirUtils.setBundle(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT.concat(Constants.FORWARD_SLASH)
                        .concat(labTestDTO.getId()), Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT,
                diagnosticReport, bundle, provenance);
        return bundle;
    }

    /**
     *  <p>
     *      This method to map the investigation details in DiagnosticReport.
     *  </p>
     *
     * @param labTest investigation details
     * @param encounterId encounter id
     * @return diagnostic report
     */
    private DiagnosticReport mapDiagnosticReport(LabTestDTO labTest, String encounterId) {
        DiagnosticReport diagnosticReport = new DiagnosticReport();
        if (Objects.nonNull(labTest)) {
            diagnosticReport.setStatus((Objects.nonNull(labTest.getLabTestResults()))
                    && !(labTest.getLabTestResults().isEmpty())
                    ? DiagnosticReport.DiagnosticReportStatus.FINAL
                    : DiagnosticReport.DiagnosticReportStatus.REGISTERED);
            diagnosticReport.addIdentifier()
                    .setSystem(FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL)
                    .setValue(labTest.getTestName());
            diagnosticReport.setIssued(labTest.getRecommendedOn());
            diagnosticReport.setSubject(new Reference(labTest.getPatientId()));
            diagnosticReport.setEncounter(new Reference(encounterId));
            diagnosticReport.addPerformer().setDisplay(labTest.getRecommendedName())
                    .setReference(Constants.FHIR_RESOURCE_PRACTITIONER.concat(Constants.FORWARD_SLASH)
                            .concat(labTest.getRecommendedBy()));
            if (Objects.nonNull(labTest.getCodeDetails())) {
                diagnosticReport.getCode().setText(labTest.getTestName())
                        .addCoding().setDisplay(labTest.getTestName())
                        .setSystem(labTest.getCodeDetails().getUrl())
                        .setCode(labTest.getCodeDetails().getCode());
            }
        }
        return diagnosticReport;
    }

    /**
     * <p>
     *     To map the investigation result details in Observation and add to bundle.
     * </p>
     *
     * @param labTestResult investigation result details
     * @param encounterId encounter id
     * @param provenance provence details
     * @param patientId patient identifier
     * @param bundle bundle reference
     * @return id of the investigation result details
     */
    private String createObservation(LabTestResultDTO labTestResult, String encounterId,
                                     ProvenanceDTO provenance, String patientId, Bundle bundle) {
        String uuid = fhirUtils.getUniqueId();
        Observation observation = new Observation();
        observation.setEncounter(new Reference(encounterId));
        observation.setStatus(Observation.ObservationStatus.FINAL);
        observation.addIdentifier()
                .setSystem(FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL)
                .setValue(labTestResult.getName());
        observation.addPerformer().setDisplay(labTestResult.getPerformedName())
                .setReference(Constants.FHIR_RESOURCE_PRACTITIONER.concat(Constants.FORWARD_SLASH)
                        .concat(labTestResult.getPerformedBy()));
        observation.setSubject(new Reference().setReference(patientId));
        if (Objects.nonNull(labTestResult.getCodeDetails())) {
            observation.getCode().setText(labTestResult.getName())
                    .addCoding().setDisplay(labTestResult.getName())
                    .setCode(labTestResult.getCodeDetails().getCode())
                    .setSystem(labTestResult.getCodeDetails().getUrl());
        }
        observation.setIssued(labTestResult.getTestedOn());
        if (Objects.nonNull(labTestResult.getResource())) {
            switch (labTestResult.getResource()) {
                case Constants.STRING_NAME:
                    observation.setValue(new org.hl7.fhir.r4.model.StringType(labTestResult.getValue()));
                    break;
                case Constants.CODE_NAME:
                    observation.setValue(new org.hl7.fhir.r4.model.CodeableConcept().setText(labTestResult.getValue()));
                    break;
                case Constants.BOOLEAN_NAME:
                    observation.setValue(new org.hl7.fhir.r4.model
                            .BooleanType(Boolean.parseBoolean(labTestResult.getValue())));
                    break;
                case Constants.DATE_NAME:
                    observation.setValue(new DateTimeType(labTestResult.getValue()));
                    break;
                case Constants.QUANTITY_NAME:
                    Quantity value = new Quantity(null, Double.valueOf(labTestResult.getValue()),
                            null, null, labTestResult.getUnit());
                    observation.setValue(value);
                    break;
                case Constants.INTEGER_NAME:
                    observation.setValue(new org.hl7.fhir.r4.model
                            .IntegerType(Integer.parseInt(labTestResult.getValue())));
                    break;
            }
        }
        String id = StringUtil.concatString(Constants.FHIR_RESOURCE_OBSERVATION,
                Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(id,
                StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST, observation,
                bundle, provenance);
        return id;
    }

    /**
     *  <p>
     *      To map the diagnosticReport details in labTestDTO.
     *  </p>
     *
     * @param diagnosticReport investigatedDetails
     * @return labTestDTO
     */
    private LabTestDTO mapDiagnosticReportToLabTestDTO(DiagnosticReport diagnosticReport, boolean showResult) {
        LabTestDTO labTestDTO = new LabTestDTO();
        if (Objects.nonNull(diagnosticReport)) {
            labTestDTO.setId(diagnosticReport.getIdPart());
            labTestDTO.setRecommendedOn(diagnosticReport.getIssued());
            labTestDTO.setTestName(diagnosticReport.getIdentifier().getFirst().getValue());
            labTestDTO.setTestedOn(diagnosticReport.getEffectiveDateTimeType().getValue());
            labTestDTO.setRecommendedBy(fhirUtils.getIdFromReference(
                    diagnosticReport.getPerformer().getFirst().getReference()));
            labTestDTO.setRecommendedName(getPractitionerName(labTestDTO.getRecommendedBy()));
            labTestDTO.setPatientId(fhirUtils.getIdFromReference(diagnosticReport.getSubject().getReference()));
            List<LabTestResultDTO> results = new ArrayList<>();
            if (showResult && Objects.nonNull(diagnosticReport.getResult()) && !diagnosticReport.getResult().isEmpty()) {
                diagnosticReport.getResult().stream().forEach(id -> {
                    String observationId = fhirUtils.getIdFromReference(id.getReference());
                    Bundle observationBundle = restApiUtil.getBatchRequest(String
                            .format(Constants.OBSERVATION_QUERY_WITH_ID, observationId, labTestDTO.getPatientId()));
                    observationBundle.getEntry().forEach(entry -> {
                        if (entry.getResource() instanceof Observation observation) {
                                    results.add(mapInvestigationResult(observation));
                        }
                    });
                });
            }
            labTestDTO.setLabTestResults(results.isEmpty() ? null : results);
            labTestDTO.setLabTestCustomization(showResult ? adminServiceApiInterface.getLabTestCustomizationByName(
                    CommonUtil.getAuthToken(), CommonUtil.getClient(), new SearchRequestDTO(labTestDTO.getTestName(),
                            UserContextHolder.getUserDto().getCountry().getId())) : null);
        }
        return labTestDTO;
    }

    /**
     *  <p>
     *  This method is used to get the practitioner name.
     *  </p>
     *
     * @param recommendedBy id of the practitioner
     * @return String name of the practitioner
     */
    private String getPractitionerName(String recommendedBy) {
        Bundle bundle = restApiUtil.getBatchRequest(String.format(Constants.PRACTIIONER_PARAMS, recommendedBy));
        String practitionerName = null;
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            Practitioner practitioner = (Practitioner) entry.getResource();
            practitionerName = practitioner.getName().getFirst().getText();
        }
        return practitionerName;
    }

    /**
     *  <p>
     *      To map the investigated result details in labTestResultDetails.
     *  </p>
     *
     * @param observation investigated result details
     * @return labTestResultDetails
     */
    private  LabTestResultDTO mapInvestigationResult(Observation observation) {
        LabTestResultDTO labTestResult = new LabTestResultDTO();
        labTestResult.setId(observation.getId());
        labTestResult.setName(observation.getIdentifier().getFirst().getValue());
        labTestResult.setPatientId(fhirUtils.getIdFromReference(observation.getSubject().getReference()));
        labTestResult.setPerformedBy(fhirUtils.getIdFromReference(observation.getPerformer().getFirst().getReference()));
        labTestResult.setPerformedName(getPractitionerName(labTestResult.getPerformedBy()));
        labTestResult.setTestedOn(observation.getIssued());
        labTestResult.setValue((observation.hasValueQuantity() ? String.valueOf(observation.getValueQuantity().getValue())
                : (observation.hasValueBooleanType() ? String.valueOf(observation.getValueBooleanType().getValue())
                : (observation.hasValueIntegerType() ? String.valueOf(observation.getValueIntegerType().getValue())
                : (observation.hasValueCodeableConcept() ? String.valueOf(observation.getValueCodeableConcept().getCoding().getFirst().getCode())
                : (observation.hasValueDateTimeType() ? String.valueOf(observation.getValueDateTimeType().getValue())
                : (observation.hasValueStringType() ? String.valueOf(observation.getValueStringType().getValue())
                : null)))))));
        labTestResult.setUnit(observation.hasValueQuantity() ? observation.getValueQuantity().getUnit() : null);
        CodeableConcept code = observation.getCode();
        if (Objects.nonNull(code) && code.hasCoding()) {
            labTestResult.setCodeDetails(new Code(code.getCoding().get(0).getCode(), code.getCoding().get(0).getSystem()));
        }
        return labTestResult;
    }

    /**
     *  <p>
     *      This method to get the list of the investigatedDetails.
     *  </p>
     *
     * @param requestDTO request details
     * @return list of the investigatedDetails
     */
    @Override
    public List<LabTestDTO> getListOfInvestigatedDetails(RequestDTO requestDTO) {
       List<LabTestDTO> investigations = new ArrayList<>();
        if (Objects.nonNull(requestDTO.getPatientReference())) {
            String encounterUrl = String.format(Constants.DIAGNOSTIC_REPORT_QUERY_WITH_STATUS, FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                    requestDTO.getPatientReference(), String.join(Constants.COMMA,
                            List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)));
            Bundle investigationBundle = restApiUtil.getBatchRequest(encounterUrl);
            investigationBundle.getEntry().forEach(resource -> {
                if (resource.getResource() instanceof DiagnosticReport diagnosticReport) {
                    investigations.add(mapDiagnosticReportToLabTestDTO(diagnosticReport, Boolean.TRUE));
                    }
            });
        }
        return investigations;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String,String> removeInvestigation(String id, ProvenanceDTO provenance) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle diagnosticReportBundle = restApiUtil.getBatchRequest( String.format(Constants.DIAGNOSTIC_REPORT_QUERY,id));
        diagnosticReportBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof DiagnosticReport diagnosticReport) {
                diagnosticReport.setStatus(DiagnosticReport.DiagnosticReportStatus.CANCELLED);
                fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT,
                                Constants.FORWARD_SLASH, diagnosticReport.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, diagnosticReport.getIdPart()),
                        Bundle.HTTPVerb.PUT, diagnosticReport, bundle, provenance);
                restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
            }
        });
        return Map.of(Constants.ID, id);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public LabTestHistoryDTO getInvestigatedDetails(RequestDTO request) {
        if (Objects.isNull(request.getPatientReference())) {
            throw new SpiceValidation(2003);
        }
        if (Objects.nonNull(request.getEncounterId())) {
            return getInvestigationHistoryByEncounter(request);
        } else {
            List<Map<String, Object>> encounters = getEncounterHistory(request);
            if (encounters.isEmpty()) {
                return new LabTestHistoryDTO();
            } else {
                String encounterId = (String) encounters.get(0).get(Constants.ID);
                request.setEncounterId(encounterId);
                LabTestHistoryDTO labTestHistoryDTO = getInvestigationHistoryByEncounter(request);
                labTestHistoryDTO.setHistory(encounters);
                return labTestHistoryDTO;
            }
        }
    }

    /**
     * Get investigation history by encounter
     *
     * @param requestDTO
     * @return labTestHistoryDTO
     */
    private LabTestHistoryDTO getInvestigationHistoryByEncounter(RequestDTO requestDTO) {
        LabTestHistoryDTO labTestHistoryDTO = new LabTestHistoryDTO();
        String encounterUrl = String.format(Constants.GET_ENCOUNTER_BY_ID_QUERY, requestDTO.getEncounterId());
        Bundle encounterBundle = restApiUtil.getBatchRequest(encounterUrl);
        encounterBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof Encounter encounter) {
                labTestHistoryDTO.setEncounterId(encounter.getIdPart());
                labTestHistoryDTO.setDateOfReview(encounter.getPeriod().getStart());
                labTestHistoryDTO.setPatientReference(encounter.getSubject().getReferenceElement().getIdPart());
            }
        });
        String investigationUrl = String.format(Constants.INVESTIGATION_LIST_PARAMS,
                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL, requestDTO.getPatientReference(),
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)));
        Bundle investigationBundle = restApiUtil.getBatchRequest(investigationUrl);
        List<String> investigationIds = investigationBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(DiagnosticReport.class::isInstance)
                .map(resource -> resource.getIdPart())
                .collect(Collectors.toList());
        labTestHistoryDTO.setInvestigations(getInvestigationHistoryByInvestigatedIds(investigationIds, requestDTO.getEncounterId()));

        return labTestHistoryDTO;
    }

    /**
     * Get investigation history by medication ids
     *
     * @param investigatedIds
     * @param encounterId
     * @return List of investigation details
     */
    private List<LabTestDTO> getInvestigationHistoryByInvestigatedIds(List<String> investigatedIds, String encounterId) {
        List<LabTestDTO> investigations = new ArrayList<>();
        for (String diagnosticReportId : investigatedIds) {
            String diagnosticReportUrl = String.format(Constants.INVESTIGATION_HISTORY, diagnosticReportId);
            Bundle diagnosticReportBundle = restApiUtil.getBatchRequest(diagnosticReportUrl);
            for (Bundle.BundleEntryComponent component : diagnosticReportBundle.getEntry()) {
                if (component.getResource() instanceof DiagnosticReport diagnosticReport
                        && encounterId.equals(fhirUtils.getIdFromReference(diagnosticReport.getEncounter().getReference()))) {
                    LabTestDTO labTestDTO = mapDiagnosticReportToLabTestDTO(diagnosticReport, Boolean.FALSE);
                    investigations.add(labTestDTO);
                break;
                }
            }
        }
        return investigations;
    }

    /**
     * Get encounter history of patient.
     *
     * @param request
     * @return List<Map < String, Object>>
     */
    private List<Map<String, Object>> getEncounterHistory(RequestDTO request) {
        List<Map<String, Object>> encounterList = new ArrayList<>();
        String url = String.format(Constants.GET_INVESTIGATION_ENCOUNTER_QUERY, request.getPatientReference(),
                StringUtil.concatString(FhirIdentifierConstants.INVESTIGATION_STATUS_SYSTEM_URL, Constants.VERTICAL_BAR, Constants.INVESTIGATED));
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
    public List<LabTestDTO> getInvestigationsByEncounter(String encounterId, String patientReference) {
        String investigationUrl = String.format(Constants.INVESTIGATION_LIST_PARAMS,
                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL, patientReference,
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)));
        Bundle investigatedBundle = restApiUtil.getBatchRequest(investigationUrl);
        List<String> investigatedIds = investigatedBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(DiagnosticReport.class::isInstance)
                .map(resource -> resource.getIdPart())
                .collect(Collectors.toList());
        return getInvestigationHistoryByInvestigatedIds(investigatedIds, encounterId);
    }
}
