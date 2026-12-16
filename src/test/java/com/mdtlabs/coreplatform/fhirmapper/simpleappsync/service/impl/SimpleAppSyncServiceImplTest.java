package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import ca.uhn.fhir.context.FhirContext;
import org.hl7.fhir.r4.model.Appointment;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppChangeDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppChangesDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppChangesRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppPatientRecordsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppPatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppRecordDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppResourceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppResourceRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SimpleAppSubscriptionRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The FHIR side of simple-app-service's synchronisation: change searches with their filters, skip list, limit and paging;
 * reads with 200 / 404 / 410; patient records; the registering facility; member base-entity-ids; and Subscription writes.
 */
class SimpleAppSyncServiceImplTest {

    private static final String CLINICAL_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-clinical";
    private static final String VERIFICATION_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-ver-status";
    private static final Instant SINCE = Instant.parse("2026-12-03T08:00:00Z");
    private static final FhirContext FHIR = FhirContext.forR4();

    private final RestApiUtil restApiUtil = mock(RestApiUtil.class);
    private static final String HOOKS = "http://simpleappservice:8095/fhir-hooks";
    private final SimpleAppSyncPolicy policy = new SimpleAppSyncPolicy(
            "Patient,Observation,Condition,Appointment,MedicationRequest,Encounter,Medication",
            "Patient,Observation,Condition,Appointment,MedicationRequest", HOOKS + "/");
    private final SimpleAppSyncServiceImpl service = new SimpleAppSyncServiceImpl(restApiUtil, FHIR, policy);

    private static <T extends Resource> T withMeta(T resource, String id, long version, Instant updated) {
        resource.setId(id);
        resource.getMeta().setVersionId(String.valueOf(version)).setLastUpdated(Date.from(updated));
        return resource;
    }

    private static Bundle bundle(Resource... resources) {
        Bundle bundle = new Bundle();
        for (Resource resource : resources) {
            bundle.addEntry().setResource(resource);
        }
        return bundle;
    }

    /** A Condition with a diagnosis code. */
    private static Condition coded(Condition condition) {
        condition.getCode().addCoding().setSystem("http://snomed.info/sct").setCode("38341003");
        return condition;
    }

    /** A Condition whose code has text and a coding without a code: not coded. */
    private static Condition textOnly(Condition condition) {
        condition.getCode().setText("Hypertension").addCoding().setDisplay("Hypertension");
        return condition;
    }

    /** How UHIS writes a confirmed hypertension diagnosis: the key as code.text, no coding. */
    private static Condition uhisHypertension(Condition condition) {
        condition.getCode().setText("hypertension");
        return condition;
    }

    /** The clinical status as {@code FhirUtils.buildClinicalStatus} writes it: code and text. */
    private static Condition clinical(Condition condition, String status) {
        condition.getClinicalStatus().setText(status).addCoding().setSystem(CLINICAL_SYSTEM).setCode(status);
        return condition;
    }

    private static Condition verification(Condition condition, String system, String code) {
        condition.getVerificationStatus().addCoding().setSystem(system).setCode(code);
        return condition;
    }

    /** The {@code coded} flag the change search gives each Condition, in order. */
    private List<Boolean> codedFlags(Condition... conditions) {
        Resource[] found = new Resource[conditions.length];
        for (int i = 0; i < conditions.length; i++) {
            found[i] = withMeta(conditions[i], String.valueOf(i + 1), 1, SINCE.plusSeconds(i + 1L));
        }
        when(restApiUtil.getBatchRequestWithoutSearchCache(anyString(), eq("49"))).thenReturn(bundle(found));
        SimpleAppChangesRequestDTO request = changes(49, "Condition", 10);
        request.setRequireCode(true);
        return service.changes(request).getChanges().stream().map(SimpleAppChangeDTO::isCoded).toList();
    }

    private static SimpleAppChangesRequestDTO changes(Integer partition, String type, Integer limit) {
        return new SimpleAppChangesRequestDTO(partition, type, SINCE, null, null, null, false, limit);
    }

    // ---- changes ---------------------------------------------------------------------------------------------------------

    @Test
    void aChangeSearch_carriesItsFilters_andReadsThePartitionWithoutTheSearchCache() {
        when(restApiUtil.getBatchRequestWithoutSearchCache(anyString(), eq("49")))
                .thenReturn(bundle(withMeta(new Observation(), "900", 3, SINCE.plusSeconds(1))));
        SimpleAppChangesRequestDTO request = new SimpleAppChangesRequestDTO(49, "Observation", SINCE, SINCE.plusSeconds(60), null,
                List.of("http://loinc.org|85354-9", "http://snomed.info/sct|405176005"), true, 200);

        SimpleAppChangesDTO result = service.changes(request);

        assertEquals(1, result.getChanges().size());
        assertEquals("900", result.getChanges().get(0).getId());
        assertEquals(3L, result.getChanges().get(0).getVersion());
        assertEquals(SINCE.plusSeconds(1), result.getChanges().get(0).getLastUpdated());
        assertFalse(result.isMore());
        ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil, times(1)).getBatchRequestWithoutSearchCache(url.capture(), eq("49"));
        String first = url.getAllValues().get(0);
        assertTrue(first.startsWith("Observation?_lastUpdated=ge2026-12-03T08:00:00Z&_lastUpdated=lt2026-12-03T08:01:00Z"));
        assertTrue(first.contains("&code=http://loinc.org|85354-9,http://snomed.info/sct|405176005"));
        assertFalse(first.contains(":missing"), "fhir-server builds invalid SQL for code:missing with partitioning");
        assertTrue(first.contains("_sort=_lastUpdated,_id&_elements=id,meta,code,clinicalStatus,verificationStatus&_count=201"), "the limit and one more, in one page");
        assertTrue(result.getChanges().get(0).isCoded(), "only Conditions can be uncoded");
        assertTrue(first.endsWith("&_getpagesoffset=0"));
    }

    @Test
    void codedConditionsOnly_readsTheCode_andFlagsAConditionWithoutOne_insteadOfFilteringInTheSearch() {
        when(restApiUtil.getBatchRequestWithoutSearchCache(anyString(), eq("49"))).thenReturn(bundle(
                withMeta(coded(new Condition()), "1", 1, SINCE.plusSeconds(1)), withMeta(new Condition(), "2", 1, SINCE.plusSeconds(2)),
                withMeta(textOnly(new Condition()), "3", 1, SINCE.plusSeconds(3))));
        SimpleAppChangesRequestDTO request = changes(49, "Condition", 10);
        request.setRequireCode(true);

        SimpleAppChangesDTO result = service.changes(request);

        assertEquals(List.of("1", "2", "3"), result.getChanges().stream().map(SimpleAppChangeDTO::getId).toList());
        assertEquals(List.of(true, false, false), result.getChanges().stream().map(SimpleAppChangeDTO::isCoded).toList());
        ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil, times(1)).getBatchRequestWithoutSearchCache(url.capture(), eq("49"));
        assertFalse(url.getAllValues().get(0).contains(":missing"));
        assertTrue(url.getAllValues().get(0).contains("&_elements=id,meta,code,clinicalStatus,verificationStatus&"));
    }

    @Test
    void aUhisHypertensionDiagnosisWithOnlyText_isCoded() {
        when(restApiUtil.getBatchRequestWithoutSearchCache(anyString(), eq("49"))).thenReturn(bundle(
                withMeta(uhisHypertension(new Condition()), "1", 1, SINCE.plusSeconds(1))));
        SimpleAppChangesRequestDTO request = changes(49, "Condition", 10);
        request.setRequireCode(true);

        SimpleAppChangesDTO result = service.changes(request);

        assertEquals(List.of(true), result.getChanges().stream().map(SimpleAppChangeDTO::isCoded).toList());
    }

    @Test
    void enrolment_queuesOnlyTheSelectedDiagnosis() {
        assertEquals(List.of(false, false), codedFlags(clinical(uhisHypertension(new Condition()), "inactive"),
                clinical(coded(new Condition()), "inactive")), "no diagnosis selected");
        assertEquals(List.of(true, false), codedFlags(clinical(uhisHypertension(new Condition()), "active"),
                clinical(coded(new Condition()), "inactive")), "hypertension only");
        assertEquals(List.of(true, true), codedFlags(clinical(uhisHypertension(new Condition()), "active"),
                clinical(coded(new Condition()), "active")), "both selected");
    }

    @Test
    void aDiagnosisThatIsNoLongerCurrentOrIsNegated_isNotQueued() {
        Condition retired = coded(new Condition());
        retired.getClinicalStatus().setText("inactive");

        assertEquals(List.of(false, false, false, false), codedFlags(retired, clinical(coded(new Condition()), "resolved"),
                verification(clinical(coded(new Condition()), "active"), VERIFICATION_SYSTEM, "refuted"),
                verification(coded(new Condition()), VERIFICATION_SYSTEM, "entered-in-error")));
    }

    @Test
    void aDiagnosisWithoutAClinicalStatusCode_orWithOtherCodings_isQueued() {
        Condition activeText = coded(new Condition());
        activeText.getClinicalStatus().setText("active").addCoding().setSystem("http://snomed.info/sct").setCode("55561003");

        assertEquals(List.of(true, true, true, true), codedFlags(coded(new Condition()), activeText,
                clinical(coded(new Condition()), "recurrence"),
                verification(clinical(coded(new Condition()), "active"), "http://snomed.info/sct", "38341003")));
    }

    @Test
    void withoutTheCodeRule_everyConditionIsCoded_andOnlyIdAndMetaAreRead() {
        when(restApiUtil.getBatchRequestWithoutSearchCache(anyString(), eq("49")))
                .thenReturn(bundle(withMeta(new Condition(), "2", 1, SINCE.plusSeconds(2))));

        SimpleAppChangesDTO result = service.changes(changes(49, "Condition", 10));

        assertTrue(result.getChanges().get(0).isCoded());
        verify(restApiUtil, times(1)).getBatchRequestWithoutSearchCache(contains("&_elements=id,meta&"), eq("49"));
    }

    @Test
    void anIdHandledAtExactlySince_isSkipped_butTheSameIdLaterIsNot() {
        when(restApiUtil.getBatchRequestWithoutSearchCache(anyString(), eq("49"))).thenReturn(bundle(
                withMeta(new Condition(), "1", 1, SINCE), withMeta(new Condition(), "2", 1, SINCE),
                withMeta(new Condition(), "1", 2, SINCE.plusMillis(1))), new Bundle());
        SimpleAppChangesRequestDTO request = changes(49, "Condition", 10);
        request.setSkipIds(List.of("1"));

        List<String> ids = service.changes(request).getChanges().stream().map(c -> c.getId() + "@" + c.getVersion()).toList();

        assertEquals(List.of("2@1", "1@2"), ids);
    }

    @Test
    void theLimitStopsTheSearch_andSaysMoreAreLeft() {
        when(restApiUtil.getBatchRequestWithoutSearchCache(anyString(), anyString())).thenReturn(bundle(
                withMeta(new Patient(), "1", 1, SINCE), withMeta(new Patient(), "2", 1, SINCE), withMeta(new Patient(), "3", 1, SINCE)));

        SimpleAppChangesDTO result = service.changes(changes(0, "Patient", 2));

        assertEquals(2, result.getChanges().size());
        assertTrue(result.isMore());
        verify(restApiUtil).getBatchRequestWithoutSearchCache(anyString(), eq(Constants.SIMPLEAPP_SYNC_DEFAULT_TENANT));
    }

    private static Bundle withNext(Bundle bundle) {
        bundle.addLink().setRelation(org.hl7.fhir.instance.model.api.IBaseBundle.LINK_NEXT).setUrl("http://fhirserver/fhir?_getpages=x");
        return bundle;
    }

    @Test
    void aCallIsOneSearch_sizedToTheLimitAndTheSkippedIds_withoutAnExtraSearchForTheEnd() {
        when(restApiUtil.getBatchRequestWithoutSearchCache(anyString(), eq("49"))).thenReturn(bundle(withMeta(new Patient(), "1", 1, SINCE)));
        SimpleAppChangesRequestDTO request = changes(49, "Patient", 500);
        request.setSkipIds(List.of("7", "8", "9"));

        assertFalse(service.changes(request).isMore());
        verify(restApiUtil, times(1)).getBatchRequestWithoutSearchCache(String.format(Constants.SIMPLEAPP_SYNC_CHANGES_SEARCH, "Patient",
                "2026-12-03T08:00:00Z", "", Constants.SIMPLEAPP_SYNC_ELEMENTS, 504) + "&_getpagesoffset=0", "49");
        assertEquals(1001, SimpleAppSyncServiceImpl.changesPageSize(1000, 0));
        assertEquals(Constants.SIMPLEAPP_SYNC_CHANGES_MAX_PAGE_SIZE, SimpleAppSyncServiceImpl.changesPageSize(1000, 5000));
        assertEquals(Constants.SIMPLEAPP_SYNC_CHANGES_MAX_PAGE_SIZE, SimpleAppSyncServiceImpl.changesPageSize(1000, Integer.MAX_VALUE));
    }

    @Test
    void pagesAreWalkedByOffset_whileTheServerNamesANextPage_fromWhereTheLastPageEnded() {
        // a server that caps _count returns fewer than asked, with a next link: the offset follows what came back
        when(restApiUtil.getBatchRequestWithoutSearchCache(anyString(), eq("49"))).thenReturn(
                withNext(bundle(withMeta(new Patient(), "1", 1, SINCE))), withNext(bundle(withMeta(new Patient(), "2", 1, SINCE))),
                new Bundle());

        assertEquals(2, service.changes(changes(49, "Patient", 10)).getChanges().size());
        String search = String.format(Constants.SIMPLEAPP_SYNC_CHANGES_SEARCH, "Patient", "2026-12-03T08:00:00Z", "",
                Constants.SIMPLEAPP_SYNC_ELEMENTS, 11);
        verify(restApiUtil).getBatchRequestWithoutSearchCache(search + "&_getpagesoffset=1", "49");
        verify(restApiUtil).getBatchRequestWithoutSearchCache(search + "&_getpagesoffset=2", "49");

        Bundle totalled = withNext(bundle(withMeta(new Patient(), "3", 1, SINCE)));
        totalled.setTotal(1);
        when(restApiUtil.getBatchRequestWithoutSearchCache(anyString(), eq("50"))).thenReturn(totalled);
        assertFalse(service.changes(changes(50, "Patient", 10)).isMore());
        verify(restApiUtil, times(1)).getBatchRequestWithoutSearchCache(anyString(), eq("50"));
    }

    @Test
    void badChangeRequests_are400_beforeAnySearch() {
        SimpleAppChangesRequestDTO noSince = changes(49, "Patient", 10);
        noSince.setSince(null);
        SimpleAppChangesRequestDTO badCode = changes(49, "Observation", 10);
        badCode.setCodes(List.of("no-bar"));
        for (SimpleAppChangesRequestDTO bad : List.of(changes(null, "Patient", 10), changes(-1, "Patient", 10),
                changes(49, "patient&x=1", 10), changes(49, "Patient", 0), changes(49, "Patient", 1001), changes(49, "Patient", null),
                noSince, badCode)) {
            assertThrows(BadRequestException.class, () -> service.changes(bad));
        }
        assertThrows(BadRequestException.class, () -> service.changes(null));
        verify(restApiUtil, never()).getBatchRequestWithoutSearchCache(anyString(), any());
    }

    @Test
    void aFhirFailure_isAnError_neverAnEmptyAnswer() {
        when(restApiUtil.getBatchRequestWithoutSearchCache(anyString(), any())).thenThrow(new BadRequestException(1006, "boom"));
        SimpleAppChangesRequestDTO request = changes(49, "Patient", 10);

        assertThrows(IllegalStateException.class, () -> service.changes(request));
    }

    // ---- resource --------------------------------------------------------------------------------------------------------

    private static String json(Resource resource) {
        return FHIR.newJsonParser().encodeResourceToString(resource);
    }

    @Test
    void aReadInAPartition_isFound_withItsVersion_andItsCreationTime() {
        String current = json(withMeta(new Patient(), "600", 3, SINCE.plusSeconds(60)));
        when(restApiUtil.readRaw("Patient/600", "49")).thenReturn(new RestApiUtil.RawResponse(200, current));
        when(restApiUtil.readRaw("Patient/600/_history/1", "49"))
                .thenReturn(new RestApiUtil.RawResponse(200, json(withMeta(new Patient(), "600", 1, SINCE))));

        SimpleAppResourceDTO found = service.resource(new SimpleAppResourceRequestDTO(49, "Patient", "600", true));

        assertEquals(Constants.SIMPLEAPP_SYNC_FOUND, found.getStatus());
        assertEquals(3L, found.getVersion());
        assertEquals(SINCE.plusSeconds(60), found.getLastUpdated());
        assertEquals(SINCE, found.getCreatedAt());
        assertEquals(current, found.getResource());
    }

    @Test
    void aMissingResource_isNotFound_aDeletedOne_isDeleted_andAServerError_isAnError() {
        when(restApiUtil.readRaw("Patient/1", "49")).thenReturn(new RestApiUtil.RawResponse(404, ""));
        when(restApiUtil.readRaw("Patient/2", "49")).thenReturn(new RestApiUtil.RawResponse(410, ""));
        when(restApiUtil.readRaw("Patient/3", "49")).thenReturn(new RestApiUtil.RawResponse(500, "x"));

        assertEquals(Constants.SIMPLEAPP_SYNC_NOT_FOUND, service.resource(new SimpleAppResourceRequestDTO(49, "Patient", "1", true)).getStatus());
        SimpleAppResourceDTO deleted = service.resource(new SimpleAppResourceRequestDTO(49, "Patient", "2", true));
        assertEquals(Constants.SIMPLEAPP_SYNC_DELETED, deleted.getStatus());
        assertNull(deleted.getResource());
        SimpleAppResourceRequestDTO failing = new SimpleAppResourceRequestDTO(49, "Patient", "3", false);
        assertThrows(IllegalStateException.class, () -> service.resource(failing));
        verify(restApiUtil, never()).readRaw(eq("Patient/1/_history/1"), any());
    }

    @Test
    void anUnreadableFirstVersion_leavesTheCreationTimeUnknown() {
        when(restApiUtil.readRaw("Patient/600", "49")).thenReturn(new RestApiUtil.RawResponse(200, json(withMeta(new Patient(), "600", 2, SINCE))));
        when(restApiUtil.readRaw("Patient/600/_history/1", "49")).thenReturn(new RestApiUtil.RawResponse(410, ""));
        when(restApiUtil.readRaw("Patient/601", "49")).thenReturn(new RestApiUtil.RawResponse(200, json(withMeta(new Patient(), "601", 2, SINCE))));
        when(restApiUtil.readRaw("Patient/601/_history/1", "49")).thenThrow(new IllegalStateException("down"));

        assertNull(service.resource(new SimpleAppResourceRequestDTO(49, "Patient", "600", true)).getCreatedAt());
        assertNull(service.resource(new SimpleAppResourceRequestDTO(49, "Patient", "601", true)).getCreatedAt());
    }

    @Test
    void withoutAPartition_theResourceIsSearchedAcrossPartitions() {
        when(restApiUtil.getBatchRequestWithoutSearchCache("Encounter?_id=700", null))
                .thenReturn(bundle(withMeta(new org.hl7.fhir.r4.model.Encounter(), "700", 4, SINCE)));
        when(restApiUtil.getBatchRequestWithoutSearchCache("Encounter?_id=701", null)).thenReturn(new Bundle());
        when(restApiUtil.readRaw(eq("Encounter/700/_history/1"), isNull()))
                .thenReturn(new RestApiUtil.RawResponse(200, json(withMeta(new org.hl7.fhir.r4.model.Encounter(), "700", 1, SINCE))));

        SimpleAppResourceDTO found = service.resource(new SimpleAppResourceRequestDTO(null, "Encounter", "700", true));
        assertEquals(Constants.SIMPLEAPP_SYNC_FOUND, found.getStatus());
        assertEquals(4L, found.getVersion());
        assertTrue(found.getResource().contains("\"id\":\"700\""));
        assertEquals(SINCE, found.getCreatedAt());
        assertEquals(Constants.SIMPLEAPP_SYNC_NOT_FOUND,
                service.resource(new SimpleAppResourceRequestDTO(null, "Encounter", "701", false)).getStatus());
    }

    @Test
    void aBadResourceRequest_is400() {
        for (SimpleAppResourceRequestDTO bad : List.of(new SimpleAppResourceRequestDTO(49, "Patient", "6/0", false),
                new SimpleAppResourceRequestDTO(49, "", "1", false), new SimpleAppResourceRequestDTO(-2, "Patient", "1", false))) {
            assertThrows(BadRequestException.class, () -> service.resource(bad));
        }
        assertThrows(BadRequestException.class, () -> service.resource(null));
    }

    // ---- patient records, registering facility, member base-entity-ids ---------------------------------------------------

    @Test
    void aPatientsRecords_arePerType_withOnlyCodedConditions_sorted() {
        when(restApiUtil.getAllPagesWithoutSearchCache("Condition?subject=Patient/600&_elements=id,meta,code,clinicalStatus,verificationStatus&_count=200", "49"))
                .thenReturn(bundle(withMeta(coded(new Condition()), "902", 1, SINCE), withMeta(coded(new Condition()), "901", 2, SINCE),
                        withMeta(new Condition(), "903", 1, SINCE), withMeta(textOnly(new Condition()), "904", 1, SINCE),
                        withMeta(uhisHypertension(new Condition()), "905", 1, SINCE),
                        withMeta(clinical(coded(new Condition()), "inactive"), "906", 1, SINCE)));
        when(restApiUtil.getAllPagesWithoutSearchCache(startsWith("MedicationRequest?subject=Patient/600&_elements"), eq("49")))
                .thenReturn(bundle(withMeta(new MedicationRequest(), "950", 1, SINCE)));
        when(restApiUtil.getAllPagesWithoutSearchCache(startsWith("Appointment?actor=Patient/600&_elements"), eq("49")))
                .thenReturn(bundle(withMeta(new Appointment(), "980", 5, SINCE), withMeta(new Patient(), "600", 1, SINCE)));

        List<SimpleAppRecordDTO> records = service.patientRecords(new SimpleAppPatientRecordsRequestDTO(49, "600",
                List.of("MedicationRequest", "Condition", "Appointment", "Encounter"), true)).getRecords();

        assertEquals(List.of("Appointment/980", "Condition/901", "Condition/902", "Condition/905", "MedicationRequest/950"),
                records.stream().map(r -> r.getResourceType() + "/" + r.getId()).toList());
        assertEquals(5L, records.get(0).getVersion());
        verify(restApiUtil, never()).getAllPagesWithoutSearchCache(startsWith("Encounter"), any());
    }

    @Test
    void conditionsWithoutCodes_areKept_whenNotFiltered() {
        when(restApiUtil.getAllPagesWithoutSearchCache(anyString(), eq("49"))).thenReturn(new Bundle());

        assertTrue(service.patientRecords(new SimpleAppPatientRecordsRequestDTO(49, "600", List.of("Condition"), false))
                .getRecords().isEmpty());
        verify(restApiUtil).getAllPagesWithoutSearchCache("Condition?subject=Patient/600&_elements=id,meta&_count=200", "49");
        assertTrue(service.patientRecords(new SimpleAppPatientRecordsRequestDTO(49, "600", null, true)).getRecords().isEmpty());
        assertThrows(BadRequestException.class, () -> service.patientRecords(null));
    }

    @Test
    void theRegisteringFacility_isTheOrganizationOfTheEarliestProvenanceThatNamesOne() {
        Provenance byPractitioner = new Provenance();
        byPractitioner.addAgent().setOnBehalfOf(new Reference("Practitioner/5"));
        Provenance byFacility = new Provenance();
        byFacility.addAgent().setWho(new Reference("Practitioner/5")).setOnBehalfOf(new Reference("Organization/861606"));
        Provenance later = new Provenance();
        later.addAgent().setOnBehalfOf(new Reference("Organization/999"));
        when(restApiUtil.getBatchRequestWithoutSearchCache("Provenance?target=Patient/600&_sort=_lastUpdated&_count=50", "49"))
                .thenReturn(bundle(byPractitioner, byFacility, later));
        when(restApiUtil.getBatchRequestWithoutSearchCache("Provenance?target=Patient/601&_sort=_lastUpdated&_count=50", "DEFAULT"))
                .thenReturn(bundle(byPractitioner));

        assertEquals("861606", service.registeringFacility(new SimpleAppPatientRequestDTO(49, "600")).getOrganizationId());
        assertNull(service.registeringFacility(new SimpleAppPatientRequestDTO(0, "601")).getOrganizationId());
        assertThrows(BadRequestException.class, () -> service.registeringFacility(null));
    }

    @Test
    void theReferenceSearches_needAPartition_andNeverSearchEveryPartition() {
        SimpleAppPatientRecordsRequestDTO records = new SimpleAppPatientRecordsRequestDTO(null, "600", List.of("Condition"), true);
        SimpleAppPatientRequestDTO facility = new SimpleAppPatientRequestDTO(null, "600");

        assertThrows(BadRequestException.class, () -> service.patientRecords(records));
        assertThrows(BadRequestException.class, () -> service.registeringFacility(facility));
        verifyNoInteractions(restApiUtil);
    }

    @Test
    void memberBaseEntityIds_areTheIncludedMembersIdentifiersOfThatSystemOnly() {
        RelatedPerson member = new RelatedPerson();
        member.addIdentifier().setSystem(FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL).setValue("43846");
        member.addIdentifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID).setValue("4191964792");
        Patient patient = new Patient();
        patient.addIdentifier().setSystem(FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL).setValue("not-a-member");
        when(restApiUtil.getBatchRequestWithoutSearchCache("Patient?_id=600&_include=Patient:link", "49")).thenReturn(bundle(patient, member));

        assertEquals(List.of("43846"), service.memberBaseEntityIds(new SimpleAppPatientRequestDTO(49, "600")).getValues());
        SimpleAppPatientRequestDTO withoutPatient = new SimpleAppPatientRequestDTO(49, null);
        assertThrows(BadRequestException.class, () -> service.memberBaseEntityIds(withoutPatient));
    }

    // ---- subscription ----------------------------------------------------------------------------------------------------

    private static SimpleAppSubscriptionRequestDTO subscription(Integer partition, String endpoint) {
        return new SimpleAppSubscriptionRequestDTO(partition, "simpleapp-" + partition + "-condition", "Condition?", endpoint, null,
                new ArrayList<>(List.of("X-SimpleApp-Hook-Token: s3cret")), "UHIS to SimpleApp synchronisation");
    }

    @Test
    void aSubscription_isPutIntoItsPartition_asARestHook_andTheDefaultPartitionIsDefault() {
        when(restApiUtil.putRaw(anyString(), anyString(), anyString())).thenReturn(new RestApiUtil.RawResponse(201, "{}"));

        assertTrue(service.subscription(subscription(0, "http://simpleappservice:8095/fhir-hooks/0/Condition")).isWritten());

        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil).putRaw(eq("Subscription/simpleapp-0-condition"), eq(Constants.SIMPLEAPP_SYNC_DEFAULT_TENANT), body.capture());
        org.hl7.fhir.r4.model.Subscription written = FHIR.newJsonParser().parseResource(org.hl7.fhir.r4.model.Subscription.class, body.getValue());
        assertEquals("requested", written.getStatus().toCode());
        assertEquals("rest-hook", written.getChannel().getType().toCode());
        assertEquals("http://simpleappservice:8095/fhir-hooks/0/Condition", written.getChannel().getEndpoint());
        assertFalse(written.getChannel().hasPayload(), "no payload: fhir-server sends an empty notification, no resource");
        assertEquals("X-SimpleApp-Hook-Token: s3cret", written.getChannel().getHeader().get(0).getValue());
        assertEquals("Condition?", written.getCriteria());
    }

    @Test
    void aRefusedSubscription_isAnError_withoutTheSecret() {
        when(restApiUtil.putRaw(anyString(), eq("49"), anyString())).thenReturn(new RestApiUtil.RawResponse(422, "bad"));
        SimpleAppSubscriptionRequestDTO request = subscription(49, HOOKS + "/49/Condition");

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> service.subscription(request));
        assertTrue(error.getMessage().contains("HTTP 422"));
        assertFalse(error.getMessage().contains("s3cret"));
    }

    @Test
    void anIncompleteSubscription_is400_andNothingIsWritten() {
        for (SimpleAppSubscriptionRequestDTO bad : List.of(subscription(null, "http://h"), subscription(49, " "))) {
            assertThrows(BadRequestException.class, () -> service.subscription(bad));
        }
        assertThrows(BadRequestException.class, () -> service.subscription(null));
        verify(restApiUtil, never()).putRaw(anyString(), anyString(), anyString());
    }

    @Test
    void aSubscriptionOtherThanTheSimpleAppHook_is400_andNothingIsWritten() {
        List<SimpleAppSubscriptionRequestDTO> refused = List.of(
                // another endpoint: patient data streamed to the caller's own server
                subscription(49, "https://attacker.example/collect"),
                // the hook URL of another partition, or of another type
                subscription(49, HOOKS + "/50/Condition"),
                subscription(49, HOOKS + "/49/Patient"),
                // a type the synchronisation does not capture, a filtered criteria, an id of another partition
                new SimpleAppSubscriptionRequestDTO(49, "simpleapp-49-practitioner", "Practitioner?", HOOKS + "/49/Practitioner",
                        null, List.of(), "r"),
                new SimpleAppSubscriptionRequestDTO(49, "simpleapp-49-condition", "Condition?subject=Patient/1", HOOKS + "/49/Condition",
                        null, List.of(), "r"),
                new SimpleAppSubscriptionRequestDTO(49, "simpleapp-0-condition", "Condition?", HOOKS + "/49/Condition", null,
                        List.of(), "r"),
                // a payload (the resource would travel on the hook), an extra header
                new SimpleAppSubscriptionRequestDTO(49, "simpleapp-49-condition", "Condition?", HOOKS + "/49/Condition",
                        "application/fhir+json", List.of(), "r"),
                new SimpleAppSubscriptionRequestDTO(49, "simpleapp-49-condition", "Condition?", HOOKS + "/49/Condition", null,
                        List.of("X-SimpleApp-Hook-Token: s3cret", "Authorization: Bearer x"), "r"));
        for (SimpleAppSubscriptionRequestDTO request : refused) {
            BadRequestException error = assertThrows(BadRequestException.class, () -> service.subscription(request));
            assertFalse(String.valueOf(error.getMessage()).contains("s3cret"));
        }
        verify(restApiUtil, never()).putRaw(anyString(), anyString(), anyString());
    }

    @Test
    void withoutAHookUrl_noSubscriptionIsWritten() {
        SimpleAppSyncServiceImpl unconfigured = new SimpleAppSyncServiceImpl(restApiUtil, FHIR,
                new SimpleAppSyncPolicy("Patient,Condition", "Condition", " "));
        SimpleAppSubscriptionRequestDTO request = subscription(49, HOOKS + "/49/Condition");

        assertThrows(BadRequestException.class, () -> unconfigured.subscription(request));
        verify(restApiUtil, never()).putRaw(anyString(), anyString(), anyString());
    }

    @Test
    void aTypeTheSynchronisationDoesNotRead_is400_forResourceAndChanges() {
        SimpleAppResourceRequestDTO practitioner = new SimpleAppResourceRequestDTO(null, "Practitioner", "1", false);
        SimpleAppChangesRequestDTO questionnaire = changes(49, "QuestionnaireResponse", 10);

        assertThrows(BadRequestException.class, () -> service.resource(practitioner));
        assertThrows(BadRequestException.class, () -> service.changes(questionnaire));
        verifyNoInteractions(restApiUtil);
    }

    @Test
    void theTenantOfAPartition() {
        assertEquals("DEFAULT", SimpleAppSyncServiceImpl.tenant(0));
        assertEquals("49", SimpleAppSyncServiceImpl.tenant(49));
        assertNull(SimpleAppSyncServiceImpl.tenant(null));
    }
}
