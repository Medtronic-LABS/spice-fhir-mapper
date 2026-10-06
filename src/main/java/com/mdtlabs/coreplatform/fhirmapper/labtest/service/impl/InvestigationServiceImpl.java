package com.mdtlabs.coreplatform.fhirmapper.labtest.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Practitioner;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.Code;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestResultDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.labtest.service.InvestigationService;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.NcdMedicalReviewEncounterResolver;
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

    private static final int DIAGNOSTIC_REPORT_BATCH_SIZE = 25;

    private final PatientService patientService;


    @Value("${app.tb-confirmation-lab-test-id}")
    private String tbConfirmationLabTestId;

    private final RestApiUtil restApiUtil;
    private final FhirBundlePoster fhirBundlePoster;

    private final AdminServiceApiInterface adminServiceApiInterface;

    private final CommonConverter commonConverter;

    private final PatientConverter patientConverter;

    private final FhirUtils fhirUtils;

    private final FhirAssessmentMapper fhirAssessmentMapper;

    private final NcdMedicalReviewEncounterResolver ncdMedicalReviewEncounterResolver;

    public InvestigationServiceImpl(CommonConverter commonConverter, PatientConverter patientConverter,
                                    FhirUtils fhirUtils, FhirAssessmentMapper fhirAssessmentMapper, RestApiUtil restApiUtil,
                                    PatientService patientService, AdminServiceApiInterface adminServiceApiInterface,
                                    NcdMedicalReviewEncounterResolver ncdMedicalReviewEncounterResolver, FhirBundlePoster fhirBundlePoster) {
        this.fhirBundlePoster = fhirBundlePoster;
        this.commonConverter = commonConverter;
        this.patientConverter = patientConverter;
        this.fhirUtils = fhirUtils;
        this.fhirAssessmentMapper = fhirAssessmentMapper;
        this.restApiUtil = restApiUtil;
        this.patientService = patientService;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.ncdMedicalReviewEncounterResolver = ncdMedicalReviewEncounterResolver;
    }

    /**
     * Creates or updates the (non-medical-review) Encounter for a standalone lab-test call — i.e. when
     * no {@code visitId} is present, so there is no shared {@code ncdmedicalreview} Encounter to attach to.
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
                    null, encounterDetails.getVisitId()));
        } else {
            encounterDetails.setStartTime(null);
            encounterDetails.setEndTime(new Date());
            fhirAssessmentMapper.updateEncounter(encounterDetails, bundle, null, null);
            encounterDetails.setId(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                    Constants.FORWARD_SLASH, encounterDetails.getId()));
        }
    }

    /**
     * Resolves the single shared {@code ncdmedicalreview} Encounter for the given visit and tags it
     * {@code investigation-status: Investigated}, adding it to {@code bundle} when newly built.
     *
     * @param encounterDetails Encounter Details dto
     * @param bundle           bundle object
     * @return the encounter reference to attach lab-test resources to (a real {@code Encounter/<id>} when
     *         reused, or the bundle-local placeholder when newly built in this same bundle)
     */
    private String resolveNcdMedicalReviewEncounterId(EncounterDetailsDTO encounterDetails, Bundle bundle) {
        String patientReference = fhirUtils.getIdFromReference(encounterDetails.getPatientReference());
        NcdMedicalReviewEncounterResolver.ResolvedEncounter resolvedEncounter = ncdMedicalReviewEncounterResolver.resolveOrBuild(
                encounterDetails.getVisitId(), patientReference, encounterDetails.getMemberId(),
                encounterDetails.getVillageId(), encounterDetails.getShasthyaShebikaId(), encounterDetails.getProvenance());
        Encounter encounter = resolvedEncounter.encounter();
        boolean hasInvestigationStatus = encounter.getIdentifier().stream()
                .anyMatch(identifier -> FhirIdentifierConstants.INVESTIGATION_STATUS_SYSTEM_URL.equals(identifier.getSystem()));
        if (!hasInvestigationStatus) {
            encounter.addIdentifier().setSystem(FhirIdentifierConstants.INVESTIGATION_STATUS_SYSTEM_URL).setValue(Constants.INVESTIGATED);
        }
        if (resolvedEncounter.isNew()) {
            commonConverter.setEncounterDetailsInBundle(bundle, encounter, FhirConstants.ENCOUNTER_IDENTIFIER_URL,
                    encounterDetails.getProvenance());
            bundle.getEntry().getLast().getRequest().setIfNoneExist(
                    ncdMedicalReviewEncounterResolver.getConditionalCreateMatchUrl(encounterDetails.getVisitId()));
            encounterDetails.setId(FhirConstants.ENCOUNTER_IDENTIFIER_URL);
            return FhirConstants.ENCOUNTER_IDENTIFIER_URL;
        }
        if (!hasInvestigationStatus || resolvedEncounter.needsUpdate()) {
            fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, encounter.getIdPart()),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, encounter.getIdPart()),
                    Bundle.HTTPVerb.PUT, encounter, bundle, encounterDetails.getProvenance());
        }
        encounterDetails.setId(encounter.getIdPart());
        return String.format(FhirConstants.ENCOUNTER_ID, encounter.getIdPart());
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
        String encounterId;
        if (StringUtils.isNotBlank(labTestRequest.getEncounter().getVisitId())) {
            encounterId = resolveNcdMedicalReviewEncounterId(labTestRequest.getEncounter(), bundle);
        } else {
            createEncounter(labTestRequest.getEncounter(), bundle);
            encounterId = labTestRequest.getEncounter().getId();
        }
        Map<String, String> response = new HashMap<>();
        boolean isNcdMedicalReviewVisit = StringUtils.isNotBlank(labTestRequest.getEncounter().getVisitId());
        List<DiagnosticReport> pendingInvestigations = isNcdMedicalReviewVisit
                ? getPendingInvestigations(labTestRequest.getEncounter().getPatientReference(), labTests)
                : new ArrayList<>();
        for (LabTestDTO labTest : labTests) {
            if (isNcdMedicalReviewVisit && isExistingInvestigation(labTest, pendingInvestigations)) {
                continue;
            }
            labTest.setPatientId(labTestRequest.getEncounter().getPatientReference());
            bundle = Objects.isNull(labTest.getId())
                    ? createInvestigation(labTest, bundle,
                    labTestRequest.getEncounter().getProvenance(), encounterId, response)
                    : updateInvestigationRequest(labTest, bundle,
                    encounterId, labTestRequest.getEncounter().getProvenance(), response);
        }
        Map<String, List<String>> fhirResponse = new HashMap<>();
        if (!bundle.getEntry().isEmpty()) {
            ResponseEntity<FhirResponseDTO> responseEntity = fhirBundlePoster.post(bundle);
            fhirResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        }
        return mapResponseDetails(fhirResponse, response, encounterId, labTestRequest.getEncounter().getPatientId());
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
    public Map<String, String> createOrUpdateNcdInvestigation(LabTestRequestDTO labTestRequest) {
        List<LabTestDTO> labTests = validateNcdLabTests(labTestRequest);
        Map<String, String> response = new HashMap<>();
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String url = String.format(Constants.GET_MEMBER_ID, labTestRequest.getEncounter().getMemberId());
        Bundle resultBundle = restApiUtil.getBatchRequestForCurrentUser(url);
        RelatedPerson relatedPerson = (RelatedPerson) resultBundle.getEntry().getFirst().getResource();
        Patient patient = null;
        if (Objects.isNull(labTestRequest.getEncounter().getPatientReference())) {
            ScreeningLogRequestDTO screeningLogRequestDTO = commonConverter.setPatientDetails(relatedPerson,
                    labTestRequest.getEncounter().getProvenance().getOrganizationId());
            patient = patientConverter.createPatient(patient, screeningLogRequestDTO.getBioData(),
                    screeningLogRequestDTO.getBioMetrics(), relatedPerson.getBirthDate());
            patient.setManagingOrganization(new
                    Reference(String.format(FhirConstants.ORGANIZATION_ID,
                    labTestRequest.getEncounter().getProvenance().getOrganizationId())));
            patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                    .setValue(Constants.MEDICAL_REVIEW.toLowerCase());
            relatedPerson.getIdentifier().forEach(identifier -> {
                if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)) {
                    identifier.setValue(Constants.MEDICAL_REVIEW.toLowerCase());
                }
            });
            fhirUtils.setBundle(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, relatedPerson.getIdPart()),
                    Bundle.HTTPVerb.PUT, relatedPerson, bundle, labTestRequest.getEncounter().getProvenance());

            labTestRequest.getEncounter().setPatientReference(FhirConstants.PATIENT_IDENTIFIER_URL);
            String uuid = fhirUtils.getUniqueId();
            String id = StringUtil.concatString( Constants.PATIENT,
                    Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
            fhirUtils.setBundle(id, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                    Bundle.HTTPVerb.POST, patient, bundle, labTestRequest.getEncounter().getProvenance());
            labTestRequest.getEncounter().setPatientReference(id);
        } else {
            labTestRequest.getEncounter().setPatientReference(StringUtil.concatString(String.valueOf(ResourceType.Patient),
                    Constants.FORWARD_SLASH,
                    labTestRequest.getEncounter().getPatientReference()));
        }
        Bundle transactionBundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String resolvedEncounterId = resolveNcdMedicalReviewEncounterId(labTestRequest.getEncounter(), transactionBundle);
        ResponseEntity<FhirResponseDTO> responseData = fhirBundlePoster.post(transactionBundle);
        if (Objects.isNull(responseData.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> resolvedFhirResponse = fhirUtils.getFhirIdsFromResponse(responseData.getBody());
        if (Objects.nonNull(resolvedFhirResponse.get(String.valueOf(ResourceType.Encounter)))
                && !resolvedFhirResponse.get(String.valueOf(ResourceType.Encounter)).isEmpty()) {
            resolvedEncounterId = String.format(FhirConstants.ENCOUNTER_ID,
                    resolvedFhirResponse.get(String.valueOf(ResourceType.Encounter)).getFirst());
            labTestRequest.getEncounter().setId(fhirUtils.getIdFromReference(resolvedEncounterId));
        }

        List<DiagnosticReport> pendingInvestigations = getPendingInvestigations(
                labTestRequest.getEncounter().getPatientReference(), labTests);
        for (LabTestDTO labTest : labTests) {
            if (isExistingInvestigation(labTest, pendingInvestigations)) {
                continue;
            }
            labTest.setPatientId(labTestRequest.getEncounter().getPatientReference());
            bundle = Objects.isNull(labTest.getId())
                    ? createInvestigation(labTest, bundle,
                    labTestRequest.getEncounter().getProvenance(), resolvedEncounterId, response)
                    : updateInvestigationRequest(labTest, bundle,
                    resolvedEncounterId, labTestRequest.getEncounter().getProvenance(), response);
        }
        Map<String, List<String>> fhirResponse = new HashMap<>();
        if (!bundle.getEntry().isEmpty()) {
            ResponseEntity<FhirResponseDTO> responseEntity = fhirBundlePoster.post(bundle);
            fhirResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        }
        return mapResponseDetails(fhirResponse, response, labTestRequest.getEncounter().getId(),
                labTestRequest.getEncounter().getPatientReference());
    }

    /**
     * <p>
     *  Validates that the request carries at least one investigation and that no investigation
     *  name is repeated.
     * </p>
     *
     * @param labTestRequest investigation details
     * @return the requested investigations
     */
    private List<LabTestDTO> validateNcdLabTests(LabTestRequestDTO labTestRequest) {
        List<LabTestDTO> labTests = Objects.nonNull(labTestRequest.getLabTests()) ?
                labTestRequest.getLabTests() : new ArrayList<>();
        if (labTests.isEmpty()) {
            throw new DataNotAcceptableException(1014);
        }
        Set<String> uniqueLabTestNames = new HashSet<>();
        labTests.forEach(test -> uniqueLabTestNames.add(test.getTestName()));
        if (uniqueLabTestNames.size() != labTests.size()) {
            throw new BadRequestException(1302);
        }
        return labTests;
    }

    /**
     * <p>
     *  Loads the patient's investigations that were ordered but not yet resulted
     *  ({@code registered} DiagnosticReports), so a later Nurse Follow-up that selects the same
     *  investigation again can reuse the existing one instead of creating another. The search is
     *  skipped when every requested test already carries an id, and for a patient that is being
     *  created by this very request (nothing can be pending yet). It bypasses the FHIR server's search
     *  cache: a cached result of an earlier identical lookup would not contain an investigation saved
     *  since, and the duplicate would be created again.
     * </p>
     *
     * @param patientReference {@code Patient/<id>} reference of the patient; blank or a bundle-local
     *                         {@code urn:uuid:} placeholder when the patient is new
     * @param labTests         investigations requested
     * @return pending DiagnosticReports of the patient, empty when none or not looked up
     */
    private List<DiagnosticReport> getPendingInvestigations(String patientReference, List<LabTestDTO> labTests) {
        if (StringUtils.isBlank(patientReference) || patientReference.contains(Constants.FHIR_BASE_URL)
                || labTests.stream().noneMatch(labTest -> Objects.isNull(labTest.getId()))) {
            return new ArrayList<>();
        }
        Bundle pendingBundle = restApiUtil.getBatchRequestForCurrentUserWithoutSearchCache(
                String.format(Constants.INVESTIGATION_LIST_PARAMS,
                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL, patientReference, Constants.REGISTERED_STATUS));
        return pendingBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(DiagnosticReport.class::isInstance)
                .map(DiagnosticReport.class::cast)
                .toList();
    }

    /**
     * <p>
     *  Whether the requested investigation already exists for the patient and must be left as is:
     *  either it is an already saved investigation sent back unchanged, or it is a newly prescribed
     *  one whose investigation type is already pending.
     * </p>
     *
     * @param labTest               investigation requested
     * @param pendingInvestigations pending DiagnosticReports of the patient
     * @return true when no DiagnosticReport is to be created or updated for it
     */
    private boolean isExistingInvestigation(LabTestDTO labTest, List<DiagnosticReport> pendingInvestigations) {
        if (isCarriedOverInvestigation(labTest) || isAlreadyPending(labTest, pendingInvestigations)) {
            Logger.logInfo(StringUtil.concatString("Investigation ", labTest.getTestName(),
                    " already exists for the patient; keeping the existing DiagnosticReport"));
            return true;
        }
        return false;
    }

    /**
     * <p>
     *  An investigation that was already saved in an earlier visit and is sent back unchanged: it
     *  carries the id of its DiagnosticReport but no result and no comment. Nothing is to be
     *  written for it - updating it would re-point the report to the current encounter (losing its
     *  original ordered date/visit) and mark it final without a result.
     * </p>
     *
     * @param labTest investigation requested
     * @return true when the investigation only references an existing report
     */
    private boolean isCarriedOverInvestigation(LabTestDTO labTest) {
        return Objects.nonNull(labTest.getId())
                && (Objects.isNull(labTest.getLabTestResults()) || labTest.getLabTestResults().isEmpty())
                && Objects.isNull(labTest.getComments());
    }

    /**
     * <p>
     *  A newly prescribed investigation (no id) is the same investigation type as a pending report
     *  when the lab test ids match, or - for requests that carry no lab test id - when the names
     *  match ignoring case. The existing report is kept as is, so it also keeps its first
     *  ordered date ({@code issued}).
     * </p>
     *
     * @param labTest              investigation requested
     * @param pendingInvestigations pending DiagnosticReports of the patient
     * @return true when a pending report of the same investigation type already exists
     */
    private boolean isAlreadyPending(LabTestDTO labTest, List<DiagnosticReport> pendingInvestigations) {
        if (Objects.nonNull(labTest.getId())) {
            return false;
        }
        return pendingInvestigations.stream().anyMatch(report -> {
            String reportLabTestId = getIdentifierValue(report, FhirIdentifierConstants.LAB_TEST_ID_URL);
            String reportTestName = getIdentifierValue(report, FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL);
            return (StringUtils.isNotBlank(labTest.getLabTestId()) && labTest.getLabTestId().equals(reportLabTestId))
                    || (StringUtils.isNotBlank(labTest.getTestName())
                    && labTest.getTestName().equalsIgnoreCase(reportTestName));
        });
    }

    /**
     * <p>
     *  Reads the value of the identifier with the given system from a DiagnosticReport.
     * </p>
     *
     * @param diagnosticReport report to read
     * @param system           identifier system url
     * @return identifier value, {@code null} when the report has no such identifier
     */
    private String getIdentifierValue(DiagnosticReport diagnosticReport, String system) {
        return diagnosticReport.getIdentifier().stream()
                .filter(identifier -> system.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .orElse(null);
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
            setIsReview(true, diagnosticReport);
            setResultInterpreter(diagnosticReport, provenanceDTO);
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
     * <p>
     *      Used to set the result interpreter reference.
     * <p/>
     *
     * @param diagnosticReport - Patient's diagnosis report.
     * @param provenanceDTO - User id to map the result interpreter.
     */
    private void setResultInterpreter(DiagnosticReport diagnosticReport, ProvenanceDTO provenanceDTO) {
        diagnosticReport.addResultsInterpreter(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Practitioner),
                Constants.FORWARD_SLASH, provenanceDTO.getUserId())));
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
        Bundle diagnosticReportBundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.DIAGNOSTIC_REPORT_QUERY,
                labTestDTO.getId()));
        DiagnosticReport diagnosticReport = (DiagnosticReport) diagnosticReportBundle.getEntryFirstRep().getResource();
        diagnosticReport.setSubject(new Reference(labTestDTO.getPatientId()));
        diagnosticReport.setEncounter(new Reference(encounterId));
        diagnosticReport.setStatus(DiagnosticReport.DiagnosticReportStatus.FINAL);
        if (Objects.nonNull(labTestDTO.getComments())) {
            diagnosticReport.setConclusion(labTestDTO.getComments());
        }
        if (Objects.nonNull(labTestDTO.getLabTestResults()) && !labTestDTO.getLabTestResults().isEmpty()) {
            setResultInterpreter(diagnosticReport, provenance);
            labTestDTO.getLabTestResults().forEach(labTestResultDTO -> {
                String observationId = createObservation(labTestResultDTO, encounterId, provenance,
                        labTestDTO.getPatientId(), bundle);
                DateTimeType effectiveTime = new DateTimeType(labTestResultDTO.getTestedOn());
                diagnosticReport.setEffective(effectiveTime);
                diagnosticReport.addResult(new Reference(observationId));
            });
        }
        setIsReview(true, diagnosticReport);
        fhirUtils.setBundle(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT.concat(Constants.FORWARD_SLASH)
                        .concat(labTestDTO.getId()), Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT,
                diagnosticReport, bundle, provenance);
        return bundle;
    }

    /**
     * <p>
     *      Used to set the is review key based on the condition and retain the existing identifier.
     * <p/>
     *
     * @param isReview - Review identification key
     * @param diagnosticReport - Patient diagnosis report
     */
    private void setIsReview(Boolean isReview, DiagnosticReport diagnosticReport) {
        List<Identifier> diagnosisIdentifiers = new ArrayList<>();
        Identifier reviewIdentifier = new Identifier();
        diagnosticReport.getIdentifier().forEach(identifier -> {
            if (!identifier.getSystem().equals(FhirIdentifierConstants.IS_REVIEW_SYSTEM_URL)) {
                diagnosisIdentifiers.add(identifier);
            }
        });
        if (Objects.nonNull(isReview) && isReview) {
            reviewIdentifier.setSystem(FhirIdentifierConstants.IS_REVIEW_SYSTEM_URL).
                    setValue(Boolean.TRUE.toString());
            diagnosisIdentifiers.add(reviewIdentifier);
        } else {
            reviewIdentifier.setSystem(FhirIdentifierConstants.IS_REVIEW_SYSTEM_URL).
                    setValue(Boolean.FALSE.toString());
            diagnosisIdentifiers.add(reviewIdentifier);
        }
        diagnosticReport.setIdentifier(diagnosisIdentifiers);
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
            diagnosticReport.addIdentifier()
                    .setSystem(FhirIdentifierConstants.LAB_TEST_ID_URL)
                    .setValue(labTest.getLabTestId());
            diagnosticReport.setIssued(labTest.getRecommendedOn());
            diagnosticReport.setSubject(new Reference(labTest.getPatientId()));
            diagnosticReport.setEncounter(new Reference(encounterId));
            diagnosticReport.addPerformer().setDisplay(labTest.getRecommendedName())
                    .setReference(Constants.FHIR_RESOURCE_PRACTITIONER.concat(Constants.FORWARD_SLASH)
                            .concat(labTest.getRecommendedBy()));
            diagnosticReport.getCode().setText(labTest.getTestName());
            if (Objects.nonNull(labTest.getCodeDetails())) {
               diagnosticReport.getCode()
                        .addCoding().setDisplay(labTest.getTestName())
                        .setSystem(labTest.getCodeDetails().getUrl())
                        .setCode(labTest.getCodeDetails().getCode());
            }
            if (Objects.nonNull(labTest.getComments())) {
                diagnosticReport.setConclusion(labTest.getComments());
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
        if (StringUtil.isNotBlank(encounterId)) {
            observation.setEncounter(new Reference(encounterId));
        }
        observation.setStatus(Observation.ObservationStatus.FINAL);
        observation.addIdentifier()
                .setSystem(FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL)
                .setValue(labTestResult.getName());
        observation.addPerformer().setDisplay(labTestResult.getPerformedName())
                .setReference(Constants.FHIR_RESOURCE_PRACTITIONER.concat(Constants.FORWARD_SLASH)
                        .concat(labTestResult.getPerformedBy()));
        observation.setSubject(new Reference().setReference(patientId));
        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(labTestResult.getName());
        if (Objects.nonNull(labTestResult.getCodeDetails())) {
            Coding coding = new Coding();
            coding.setSystem(labTestResult.getCodeDetails().getUrl());
            coding.setCode(labTestResult.getCodeDetails().getCode());
            coding.setDisplay(labTestResult.getName());
            codeableConcept.addCoding(coding);
        }
        observation.setCode(codeableConcept);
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
    private LabTestDTO mapDiagnosticReportToLabTestDTO(DiagnosticReport diagnosticReport, boolean showResult,
                                                       Bundle investigationBundle,
                                                       Map<String, String> practitionerNames) {
        LabTestDTO labTestDTO = new LabTestDTO();
        if (Objects.nonNull(diagnosticReport) && diagnosticReport.hasStatus()
                && !diagnosticReport.getStatus().equals(DiagnosticReport.DiagnosticReportStatus.CANCELLED)) {
            Practitioner recommendedName = getPractitionerById(investigationBundle, fhirUtils.getIdFromReference
                    (diagnosticReport.getPerformer().getFirst().getReference()));
            labTestDTO.setId(diagnosticReport.getIdPart());
            labTestDTO.setRecommendedOn(diagnosticReport.getIssued());
            labTestDTO.setTestName(diagnosticReport.getIdentifier().getFirst().getValue());
            labTestDTO.setTestedOn(diagnosticReport.getEffectiveDateTimeType().getValue());
            labTestDTO.setRecommendedName(Objects.nonNull(recommendedName) ?
                    recommendedName.getName().getFirst().getText() : null);
            labTestDTO.setComments(diagnosticReport.getConclusion());
            labTestDTO.setRecommendedBy(fhirUtils.getIdFromReference(
                    diagnosticReport.getPerformer().getFirst().getReference()));
            labTestDTO.setRecommendedName(resolvePractitionerName(labTestDTO.getRecommendedBy(), practitionerNames));
            labTestDTO.setPatientId(fhirUtils.getIdFromReference(diagnosticReport.getSubject().getReference()));
            diagnosticReport.getIdentifier().forEach(identifier -> {
                if (FhirIdentifierConstants.IS_REVIEW_SYSTEM_URL.equals(identifier.getSystem())) {
                    labTestDTO.setIsReview(Boolean.valueOf(identifier.getValue()));
                }
            });
            if (!diagnosticReport.getResultsInterpreter().isEmpty()) {
                Practitioner resultInterpreter = getPractitionerById(investigationBundle, fhirUtils.getIdFromReference
                        (diagnosticReport.getResultsInterpreter().getFirst().getReference()));
                labTestDTO.setResultUpdatedBy(Objects.nonNull(resultInterpreter) ?
                        resultInterpreter.getName().getFirst().getText() : null);
            }
            List<LabTestResultDTO> results = new ArrayList<>();
            if (showResult && Objects.nonNull(diagnosticReport.getResult()) && !diagnosticReport.getResult().isEmpty()) {
                diagnosticReport.getResult().stream().forEach(id -> {
                    String observationId = fhirUtils.getIdFromReference(id.getReference());
                    investigationBundle.getEntry().forEach(entry -> {
                        if (entry.getResource() instanceof Observation observation && observation.getIdPart().equals(observationId)) {
                            results.add(mapInvestigationResult(observation, practitionerNames));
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
     * <p>
     *      Get the practitioner by the id from bundle response.
     * <p/>
     *
     * @param response - FHIR raw bundle response
     * @param id - Practitioner Id which is used to match with the bundle entity.
     * @return - {@link  Practitioner} - Matched practitioner entity.
     */
    private Practitioner getPractitionerById(Bundle response, String id)  {
        if (Objects.nonNull(response)) {
            AtomicReference<Practitioner> practitioner = new AtomicReference<>();
            response.getEntry().stream()
                    .map(Bundle.BundleEntryComponent::getResource)
                    .filter(resource -> resource instanceof Practitioner && resource.getIdPart().equals(id)).
                    map(resource -> (Practitioner) resource).forEach(practitioner::set);
            return  practitioner.get();
        }
        return null;
    }

    /**
     *  <p>
     *  This method is used to get the practitioner name.
     *  </p>
     *
     * @param recommendedBy id of the practitioner
     * @return String name of the practitioner
     */
    /**
     * <p>
     * Resolves a practitioner name through {@code practitionerNames}, which memoizes the lookup for the
     * duration of one mapping pass. The same practitioner recommends most of a patient's investigations,
     * so the uncached path issued one identical {@code Practitioner?_id=} request per report - 896 of them
     * for a single investigation-history screen load on a patient with 1024 reports. Returns exactly what
     * {@link #getPractitionerName(String)} returns, including {@code null}, which is cached too so a
     * missing practitioner does not re-request on every row.
     * </p>
     *
     * @param recommendedBy      id of the practitioner
     * @param practitionerNames  per-request memo, keyed by practitioner id
     * @return String name of the practitioner
     */
    private String resolvePractitionerName(String recommendedBy, Map<String, String> practitionerNames) {
        if (practitionerNames.containsKey(recommendedBy)) {
            return practitionerNames.get(recommendedBy);
        }
        String practitionerName = getPractitionerName(recommendedBy);
        practitionerNames.put(recommendedBy, practitionerName);
        return practitionerName;
    }

    private String getPractitionerName(String recommendedBy) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.PRACTIIONER_PARAMS, recommendedBy));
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
    private  LabTestResultDTO mapInvestigationResult(Observation observation, Map<String, String> practitionerNames) {
        LabTestResultDTO labTestResult = new LabTestResultDTO();
        labTestResult.setId(observation.getId());
        labTestResult.setName(observation.getIdentifier().getFirst().getValue());
        labTestResult.setPatientId(fhirUtils.getIdFromReference(observation.getSubject().getReference()));
        labTestResult.setPerformedBy(fhirUtils.getIdFromReference(observation.getPerformer().getFirst().getReference()));
        labTestResult.setPerformedName(resolvePractitionerName(labTestResult.getPerformedBy(), practitionerNames));
        labTestResult.setTestedOn(observation.getIssued());
        labTestResult.setValue(getObservationValue(observation));
        labTestResult.setUnit(observation.hasValueQuantity() ? observation.getValueQuantity().getUnit() : null);
        CodeableConcept code = observation.getCode();
        if (Objects.nonNull(code) && code.hasCoding()) {
            labTestResult.setCodeDetails(new Code(code.getCoding().get(0).getCode(), code.getCoding().get(0).getSystem()));
        }
        return labTestResult;
    }

    /**
     * <p>
     * Reads an observation's value as a string, taking the first value type the observation actually
     * carries. The order of the checks is significant and matches the order these types are written -
     * quantity, boolean, integer, codeable concept, dateTime, then string.
     * </p>
     *
     * @param observation observation whose value is read
     * @return the value as a string, or {@code null} when the observation carries none of these types
     */
    private String getObservationValue(Observation observation) {
        if (observation.hasValueQuantity()) {
            return String.valueOf(observation.getValueQuantity().getValue());
        }
        if (observation.hasValueBooleanType()) {
            return String.valueOf(observation.getValueBooleanType().getValue());
        }
        if (observation.hasValueIntegerType()) {
            return String.valueOf(observation.getValueIntegerType().getValue());
        }
        if (observation.hasValueCodeableConcept()) {
            return String.valueOf(observation.getValueCodeableConcept().getCoding().getFirst().getCode());
        }
        if (observation.hasValueDateTimeType()) {
            return String.valueOf(observation.getValueDateTimeType().getValue());
        }
        if (observation.hasValueStringType()) {
            return String.valueOf(observation.getValueStringType().getValue());
        }
        return null;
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
            String encounterUrl;
            if (Objects.nonNull(requestDTO.getRoleName()) && requestDTO.getRoleName().equals(Constants.ROLE_LAB_TECHNICIAN)) {
                encounterUrl = String.format(Constants.DIAGNOSTIC_REPORT_QUERY_WITH_STATUS, FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                        requestDTO.getPatientReference(), Constants.REGISTERED_STATUS);
            } else {
                encounterUrl = String.format(Constants.DIAGNOSTIC_REPORT_QUERY_WITH_STATUS, FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                        requestDTO.getPatientReference(), String.join(Constants.COMMA,
                                List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)));
            }
            Bundle investigationBundle = restApiUtil.getAllPagesForCurrentUser(encounterUrl);
            Map<String, String> practitionerNames = new HashMap<>();
            investigationBundle.getEntry().forEach(resource -> {
                if (resource.getResource() instanceof DiagnosticReport diagnosticReport) {
                    investigations.add(mapDiagnosticReportToLabTestDTO(diagnosticReport, Boolean.TRUE,
                            investigationBundle, practitionerNames));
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
        String districtCode = fhirBundlePoster.resolveDistrictCode(provenance.getOrganizationId());
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        AtomicReference<String> encounterId = new AtomicReference<>();
        Bundle diagnosticReportBundle = restApiUtil.getBatchRequest(String.format(Constants.DIAGNOSTIC_REPORT_QUERY, id), districtCode);
        diagnosticReportBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof DiagnosticReport diagnosticReport) {
                encounterId.set(diagnosticReport.getEncounter().getReferenceElement().getIdPart());
                diagnosticReport.setStatus(DiagnosticReport.DiagnosticReportStatus.CANCELLED);
                fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT,
                                Constants.FORWARD_SLASH, diagnosticReport.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, diagnosticReport.getIdPart()),
                        Bundle.HTTPVerb.PUT, diagnosticReport, bundle, provenance);
                fhirBundlePoster.post(bundle);
            }
        });
        Bundle requestBundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle diagnosticsBundle = restApiUtil.getBatchRequest(String.format(Constants.DIAGNOSTIC_REPORT_QUERY_WITH_ENCOUNTER,
                StringUtil.concatString(ResourceType.Encounter.name(), Constants.FORWARD_SLASH, encounterId.get())), districtCode);
        if (Constants.ZERO == diagnosticsBundle.getTotal()) {
            Bundle encounterBundle = restApiUtil.getBatchRequest(String.format(Constants.GET_ENCOUNTER_BY_ID_QUERY, encounterId), districtCode);
            encounterBundle.getEntry().forEach(resource -> {
                if (resource.getResource() instanceof Encounter encounter) {
                    encounter.setStatus(Encounter.EncounterStatus.CANCELLED);
                    fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                                    Constants.FORWARD_SLASH, encounter.getIdPart()),
                            StringUtil.concatString(Constants.FHIR_BASE_URL, encounter.getIdPart()),
                            Bundle.HTTPVerb.PUT, encounter, requestBundle, provenance);
                    fhirBundlePoster.post(requestBundle);
                }
            });
        }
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
     * {@inheritDoc}
     */
    @Override
    public LabTestHistoryDTO getNcdInvestigatedDetails(RequestDTO request) {
        if (Objects.isNull(request.getPatientReference())) {
            throw new SpiceValidation(2003);
        }
        if (Objects.nonNull(request.getPatientVisitId())) {
            return getInvestigationHistoryByVisitId(request);
        } else {
            List<Map<String, Object>> encounters = getEncounterByVisit(request);
            if (encounters.isEmpty()) {
                return new LabTestHistoryDTO();
            } else {
                String encounterId = (String) encounters.getLast().get(Constants.ID);
                request.setPatientVisitId(encounterId);
                LabTestHistoryDTO labTestHistoryDTO = getInvestigationHistoryByVisitId(request);
                labTestHistoryDTO.setHistory(encounters);
                return labTestHistoryDTO;
            }
        }
    }


    /**
     * <p>
     * Gets investigation history of particular patient using patient visit id
     * and patient id.
     * </p>
     *
     * @param request   it contains patient visit id and patient id
     *
     * @return The lab test history entity
     */
    private LabTestHistoryDTO getInvestigationHistoryByVisitId(RequestDTO request) {
        LabTestHistoryDTO labTestHistoryDTO = new LabTestHistoryDTO();
        if (Objects.isNull(request.getPatientReference()) ||
                Objects.isNull(request.getPatientVisitId())) {
            throw new SpiceValidation(2003);
        }
        labTestHistoryDTO.setPatientReference(request.getPatientReference());
        labTestHistoryDTO.setEncounterId(request.getPatientVisitId());
        Optional<String> ncdMedicalReviewEncounterId = ncdMedicalReviewEncounterResolver.findExistingEncounterId(request.getPatientVisitId());
        if (ncdMedicalReviewEncounterId.isEmpty()) {
            return labTestHistoryDTO;
        }
        List<LabTestDTO> labTests = new ArrayList<>();
        String investigationHistoryUrl = String.format(Constants.INVESTIGATION_BY_ENCOUNTER,
                ResourceType.Encounter.name().concat(Constants.FORWARD_SLASH).concat(ncdMedicalReviewEncounterId.get()))
                .concat(Constants.STATUS_NOT_CANCELLED);
        Bundle investigationHistoryBundle = restApiUtil.getBatchRequestForCurrentUser(investigationHistoryUrl);
        Map<String, String> historyPractitionerNames = new HashMap<>();
        investigationHistoryBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof DiagnosticReport diagnosticReport) {
                LabTestDTO labTestDTO = mapDiagnosticReportToLabTestDTO(diagnosticReport, Boolean.FALSE,
                        investigationHistoryBundle, historyPractitionerNames);
                labTests.add(labTestDTO);
            }
        });
        labTestHistoryDTO.setInvestigations(labTests);
        return labTestHistoryDTO;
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
        Bundle encounterBundle = restApiUtil.getBatchRequestForCurrentUser(encounterUrl);
        encounterBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof Encounter encounter) {
                labTestHistoryDTO.setEncounterId(encounter.getIdPart());
                labTestHistoryDTO.setDateOfReview(encounter.getPeriod().getStart());
                labTestHistoryDTO.setPatientReference(encounter.getSubject().getReferenceElement().getIdPart());
            }
        });
        String investigationUrl = String.format(Constants.INVESTIGATION_LIST_PARAMS,
                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                StringUtil.concatString(ResourceType.Patient.name(), Constants.FORWARD_SLASH, requestDTO.getPatientReference()),
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)));
        Bundle investigationBundle = restApiUtil.getAllPagesForCurrentUser(investigationUrl);
        List<DiagnosticReport> investigationReports = investigationBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(DiagnosticReport.class::isInstance)
                .map(DiagnosticReport.class::cast)
                .collect(Collectors.toList());
        labTestHistoryDTO.setInvestigations(
                getInvestigationHistoryByInvestigatedReports(investigationReports, requestDTO.getEncounterId()));

        return labTestHistoryDTO;
    }

    /**
     * <p>
     * Selects, for each of {@code investigatedReports}, the version of that report that belongs to
     * {@code encounterId}. Reports are processed in the caller's order and matches appended in that
     * order, so the result ordering is unchanged.
     * </p>
     *
     * @param investigatedReports current versions of the patient's reports, as returned by the search
     * @param encounterId         encounter whose investigations are wanted
     * @return List of investigation details
     */
    private List<LabTestDTO> getInvestigationHistoryByInvestigatedReports(List<DiagnosticReport> investigatedReports,
                                                                         String encounterId) {
        List<LabTestDTO> investigations = new ArrayList<>();
        // Memoized across the whole loop: the same practitioner recommends most of a patient's
        // investigations, so this collapses one identical Practitioner?_id= request per matched
        // report into one request per distinct practitioner.
        Map<String, String> practitionerNames = new HashMap<>();
        for (DiagnosticReport currentVersion : investigatedReports) {
            DiagnosticReport versionOnEncounter = resolveVersionOnEncounter(currentVersion, encounterId);
            if (Objects.nonNull(versionOnEncounter)) {
                investigations.add(mapDiagnosticReportToLabTestDTO(versionOnEncounter, Boolean.FALSE, null,
                        practitionerNames));
            }
        }
        return investigations;
    }

    /**
     * <p>
     * Returns the version of {@code currentVersion} that belongs to {@code encounterId}, or {@code null}
     * when the report never belonged to it.
     * </p>
     * <p>
     * A DiagnosticReport can be reassigned to a different encounter over its lifetime (see
     * updateInvestigationRequest), so the match cannot always be answered from the current version -
     * and FHIR's per-resource {@code _history} endpoint has no multi-id batch form, so a report that
     * genuinely needs its history costs one request. Two cases avoid that request entirely:
     * </p>
     * <ul>
     *   <li>the current version is already on this encounter - {@code _history} is ordered
     *       newest-first, so the current version is exactly the one the history scan would have
     *       selected;</li>
     *   <li>the report only ever had one version, so there is no earlier encounter for
     *       {@code _history} to find.</li>
     * </ul>
     *
     * @param currentVersion current version of the report, as returned by the search
     * @param encounterId    encounter being matched
     * @return the matching version, or {@code null} when there is none
     */
    private DiagnosticReport resolveVersionOnEncounter(DiagnosticReport currentVersion, String encounterId) {
        if (isOnEncounter(currentVersion, encounterId)) {
            return currentVersion;
        }
        if (!FhirUtils.hasEarlierVersions(currentVersion)) {
            return null;
        }
        String diagnosticReportUrl = String.format(Constants.INVESTIGATION_HISTORY, currentVersion.getIdPart());
        Bundle diagnosticReportBundle = restApiUtil.getBatchRequestForCurrentUser(diagnosticReportUrl);
        return diagnosticReportBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(DiagnosticReport.class::isInstance)
                .map(DiagnosticReport.class::cast)
                .filter(diagnosticReport -> isOnEncounter(diagnosticReport, encounterId))
                .findFirst().orElse(null);
    }

    /**
     * <p>
     * Whether {@code diagnosticReport} points at {@code encounterId}. Extracted so the current-version
     * shortcut and the {@code _history} scan apply one predicate and can never drift apart.
     * </p>
     *
     * @param diagnosticReport report version under test
     * @param encounterId      encounter being matched
     * @return true when the report belongs to that encounter
     */
    private boolean isOnEncounter(DiagnosticReport diagnosticReport, String encounterId) {
        return encounterId.equals(fhirUtils.getIdFromReference(diagnosticReport.getEncounter().getReference()));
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
        Bundle bundle = restApiUtil.getAllPagesForCurrentUser(url);
        bundle.getEntry().stream().forEach(resource -> {
            Encounter encounter = (Encounter) resource.getResource();
            encounterList.add(Map.of(Constants.ID, encounter.getIdPart(), Constants.DATE, encounter.getPeriod().getStart()));
        });
        return encounterList;
    }

    /**
     * Get encounter history of patient.
     *
     * @param request
     * @return List<Map < String, Object>>
     */
    private List<Map<String, Object>> getEncounterByVisit(RequestDTO request) {
        List<Map<String, Object>> encounterList = new ArrayList<>();
        String url = String.format(Constants.GET_INVESTIGATION_ASC_ENCOUNTER_QUERY, request.getPatientReference(),
                StringUtil.concatString(FhirIdentifierConstants.INVESTIGATION_STATUS_SYSTEM_URL, Constants.VERTICAL_BAR, Constants.INVESTIGATED));
        Bundle bundle = restApiUtil.getAllPagesForCurrentUser(url);
        bundle.getEntry().stream().forEach(resource -> {
            Encounter encounter = (Encounter) resource.getResource();
            encounterList.add(Map.of(Constants.ID,  fhirUtils.getIdFromReference(encounter.getIdPart()),
                    Constants.DATE, encounter.getPeriod().getStart()));
        });
        return encounterList;
    }


    /**
     * {@inheritDoc}
     */
    public List<LabTestDTO> getInvestigationsByEncounter(String encounterId, String patientReference) {
        String investigationUrl = String.format(Constants.INVESTIGATION_LIST_PARAMS,
                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                StringUtil.concatString(ResourceType.Patient.name(), Constants.FORWARD_SLASH, patientReference),
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)));
        Bundle investigatedBundle = restApiUtil.getAllPagesForCurrentUser(investigationUrl);
        List<DiagnosticReport> investigatedReports = investigatedBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(DiagnosticReport.class::isInstance)
                .map(DiagnosticReport.class::cast)
                .collect(Collectors.toList());
        return getInvestigationHistoryByInvestigatedReports(investigatedReports, encounterId);
    }

    /**
     * <p>
     * Reduces a client-supplied lab test id to the bare FHIR id, so the batched {@code _id=} search, the
     * lookup keyed by {@code getIdPart()} and the PUT url all agree on one form. Bare ids - which is what
     * clients send - pass through untouched. A qualified {@code DiagnosticReport/<id>} would otherwise
     * miss the search and raise 1014 even though the resource exists, and build a doubled-prefix PUT url.
     * </p>
     *
     * @param labTestId id as supplied on the request, may be null
     * @return the bare id, or null when {@code labTestId} is null
     */
    private static String toBareDiagnosticReportId(String labTestId) {
        if (Objects.isNull(labTestId)) {
            return null;
        }


        int lastSlash = labTestId.lastIndexOf(Constants.FORWARD_SLASH);
        return lastSlash < Constants.ZERO
                ? labTestId
                : labTestId.substring(lastSlash + Constants.FORWARD_SLASH.length());
    }

    @Override
    public void updateInvestigationResult(LabTestRequestDTO labTestRequest) {
        long startTime = System.currentTimeMillis();
        String patientReference = labTestRequest.getEncounter().getPatientReference();
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Map<String, DiagnosticReport> diagnosticReportsById = new HashMap<>();
        List<String> diagnosticReportIds = labTestRequest.getLabTests().stream()
                .map(labTestDTO -> toBareDiagnosticReportId(labTestDTO.getId()))
                .toList();
        for (List<String> chunk : FhirUtils.partition(diagnosticReportIds, DIAGNOSTIC_REPORT_BATCH_SIZE)) {
            String investigationUrl = String.format(Constants.DIAGNOSIS_REPORT_QUERY_WITH_ID,
                    String.join(Constants.COMMA, chunk));
            Bundle investigatedBundleResult = restApiUtil.getBatchRequestForCurrentUser(investigationUrl);
            investigatedBundleResult.getEntry().stream()
                    .map(Bundle.BundleEntryComponent::getResource)
                    .filter(DiagnosticReport.class::isInstance)
                    .map(DiagnosticReport.class::cast)
                    .forEach(diagnosticReport -> diagnosticReportsById.put(diagnosticReport.getIdPart(), diagnosticReport));
        }
        for (LabTestDTO labTestDTO : labTestRequest.getLabTests()) {
            String diagnosticReportId = toBareDiagnosticReportId(labTestDTO.getId());
            DiagnosticReport diagnosticReport = diagnosticReportsById.get(diagnosticReportId);
            if (Objects.isNull(diagnosticReport)) {
                throw new DataNotAcceptableException(1014);
            }
            String patientId = StringUtil.concatString(String.valueOf(ResourceType.Patient),
                    Constants.FORWARD_SLASH, patientReference);
            labTestRequest.getEncounter().setPatientReference(patientId);
            if (Objects.nonNull(labTestDTO.getLabTestResults())) {
                setResultInterpreter(diagnosticReport, labTestRequest.getEncounter().getProvenance());
                diagnosticReport.setStatus(DiagnosticReport.DiagnosticReportStatus.FINAL);
                for (LabTestResultDTO labTestResult : labTestDTO.getLabTestResults()) {
                    String observationId = createObservation(labTestResult, labTestRequest.getEncounter().getId(),
                            labTestRequest.getEncounter().getProvenance(), patientId, bundle);
                    DateTimeType effectiveTime = new DateTimeType(labTestResult.getTestedOn());
                    diagnosticReport.setEffective(effectiveTime);
                    diagnosticReport.addResult(new Reference(observationId));
                    labTestResult.setId(observationId);
                }
            }
            setIsReview(false, diagnosticReport);
            if (Objects.nonNull(labTestDTO.getComments())) {
                diagnosticReport.setConclusion(labTestDTO.getComments());
            }
            fhirUtils.setBundle(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT.concat(Constants.FORWARD_SLASH)
                            .concat(diagnosticReportId), Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT,
                    diagnosticReport, bundle, labTestRequest.getEncounter().getProvenance());
        }
        fhirBundlePoster.post(bundle);
        Logger.logInfo(StringUtil.concatString("[updateInvestigationResult] completed in ",
                String.valueOf(System.currentTimeMillis() - startTime), " ms"));
    }

    /**
     * {@inheritDoc}
     */
    public void reviewInvestigation(RequestDTO requestDTO) {
        if(Objects.isNull(requestDTO.getId())) {
            throw new BadRequestException(1009);
        }
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        Bundle diagnosticReportBundle = restApiUtil.getBatchRequestForCurrentUser( String.format(Constants.DIAGNOSTIC_REPORT_QUERY,
                requestDTO.getId()));
        if (diagnosticReportBundle.getEntry().isEmpty()) {
            throw new DataNotAcceptableException(1014);
        }
        DiagnosticReport diagnosticReport = (DiagnosticReport) diagnosticReportBundle.getEntry().getFirst().getResource();
        diagnosticReport.setConclusion(requestDTO.getComments());
        setIsReview(true, diagnosticReport);
        fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT,
                        Constants.FORWARD_SLASH, diagnosticReport.getIdPart()),
                StringUtil.concatString(Constants.FHIR_BASE_URL, diagnosticReport.getIdPart()),
                Bundle.HTTPVerb.PUT, diagnosticReport, bundle, requestDTO.getProvenance());
        fhirBundlePoster.post(bundle);
    }

    /**
     * {@inheritDoc}
     */
    public List<LabTestDTO> getInvestigationByNames(RequestDTO requestDTO, List<String> names) {
        List<LabTestDTO> investigations = new ArrayList<>();
        String investigationUrl = String.format(Constants.INVESTIGATION_LIST_BY_NAME,
                StringUtil.concatString(ResourceType.Patient.name(), Constants.FORWARD_SLASH, requestDTO.getPatientReference()),
                String.join(Constants.COMMA, names),String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)));
        Bundle investigationBundle = restApiUtil.getBatchRequestForCurrentUser(investigationUrl);
        Map<String, String> practitionerNames = new HashMap<>();
        investigationBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof DiagnosticReport diagnosticReport) {
                investigations.add(mapDiagnosticReportToLabTestDTO(diagnosticReport, Boolean.TRUE,
                        investigationBundle, practitionerNames));
            }
        });
        return investigations;
    }

    /**
     * {@inheritDoc}
     */
    public int getLabtestCount(RequestDTO request) {
        String investigationCountUrl = String.format(Constants.INVESTIGATION_COUNT_BY_PATIENT, Constants.FINAl,
            StringUtil.concatString(ResourceType.Patient.name(), Constants.FORWARD_SLASH, request.getPatientReference()),
            FhirIdentifierConstants.IS_REVIEW_SYSTEM_URL + Constants.VERTICAL_BAR + Boolean.FALSE);
        Bundle investigationBundle = restApiUtil.getBatchRequestForCurrentUser(investigationCountUrl);
        return investigationBundle.getTotal();
    }

    @Override
    public List<LabTestDTO> getTBLatestInvestigation(RequestDTO requestDTO) {
        List<LabTestDTO> investigations = new ArrayList<>();
        String investigationUrl = String.format(Constants.INVESTIGATION_LIST,
                FhirIdentifierConstants.LAB_TEST_ID_URL, tbConfirmationLabTestId, requestDTO.getPatientReference(),
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)), String.valueOf(Constants.ONE));
        Bundle investigatedBundle = restApiUtil.getBatchRequestForCurrentUser(investigationUrl);
        Map<String, String> practitionerNames = new HashMap<>();
        investigatedBundle.getEntry().forEach(resource -> {
            if (resource.getResource() instanceof DiagnosticReport diagnosticReport) {
                boolean identifierExists = diagnosticReport.getIdentifier().stream()
                        .anyMatch(identifier -> FhirIdentifierConstants.TB_RECOVERED_INVESTIGATION_URL
                                .equals(identifier.getSystem()));
                if (!identifierExists) {
                    investigations.add(mapDiagnosticReportToLabTestDTO(diagnosticReport, Boolean.TRUE,
                            investigatedBundle, practitionerNames));
                }
            }
        });
        return investigations;
    }
}
