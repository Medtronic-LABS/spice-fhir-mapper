package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ca.uhn.fhir.context.FhirContext;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Meta;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FhirUtilsTest {

    @InjectMocks
    FhirUtils fhirUtils;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(fhirUtils, "fhirContext", FhirContext.forR4());
    }

    @Test
    void getFhirIdsFromResponse() {
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        Map<String, Object> fhirRes = new HashMap<>();
        Map<String, Object> res = new HashMap<>();

        fhirResponseDTO.setEntry(new ArrayList<>());
        fhirUtils.getFhirIdsFromResponse(fhirResponseDTO);

        fhirResponseDTO.setEntry(List.of(fhirRes));
        fhirUtils.getFhirIdsFromResponse(fhirResponseDTO);

        res.put(Constants.STATUS, Constants.CREATED);
        res.put(Constants.LOCATION, "one/two");
        fhirRes.put(Constants.RESPONSE, res);
        fhirResponseDTO.setEntry(List.of(fhirRes));
        fhirUtils.getFhirIdsFromResponse(fhirResponseDTO);

    }

    @Test
    void getClient() {
        fhirUtils.getClient("", "", "");
    }

    @Test
    void getFhirValidationResult() {
        fhirUtils.getFhirValidationResult(new Encounter());
    }

    @Test
    void setBundle() {
        fhirUtils.setBundle("url", "value", Bundle.HTTPVerb.POST, new Encounter(), new Bundle(), new ProvenanceDTO());
        fhirUtils.setBundle("url", "value", Bundle.HTTPVerb.POST, new Encounter(), new Bundle());

    }

    @Test
    void setBundle_mergesProvenanceAcrossMultipleWritesOnSameBundle() {
        Bundle bundle = new Bundle();
        ProvenanceDTO actor = new ProvenanceDTO();
        actor.setUserId("67");
        actor.setOrganizationId("11");

        fhirUtils.setBundle("Observation/1", "obs1", Bundle.HTTPVerb.POST, new Encounter(), bundle, actor);
        fhirUtils.setBundle("Observation/2", "obs2", Bundle.HTTPVerb.POST, new Encounter(), bundle, actor);

        List<Provenance> provenances = bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Provenance.class::isInstance)
                .map(Provenance.class::cast)
                .toList();

        Assertions.assertEquals(1, provenances.size(),
                "setBundle - the method every real call site uses - must merge onto one Provenance across calls, not just setCreatedBy called directly");
        Assertions.assertEquals(2, provenances.get(0).getTarget().size());
        Assertions.assertEquals(3, bundle.getEntry().size(),
                "2 resource entries + 1 shared Provenance entry, not 2 resource entries + 2 Provenance entries");
    }

    @Test
    void setBundleUsingId() {
        fhirUtils.setBundleUsingId("url", "value", Bundle.HTTPVerb.POST, new Encounter(), new Bundle(), new ProvenanceDTO());
    }

    @Test
    void setBundleUsingId_mergesOntoProvenanceFromPriorSetBundleCall() {
        Bundle bundle = new Bundle();
        ProvenanceDTO actor = new ProvenanceDTO();
        actor.setUserId("67");
        actor.setOrganizationId("11");

        fhirUtils.setBundle("Observation/1", "obs1", Bundle.HTTPVerb.POST, new Encounter(), bundle, actor);
        fhirUtils.setBundleUsingId("2", "patient2", Bundle.HTTPVerb.PUT, new Encounter(), bundle, actor);

        List<Provenance> provenances = bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Provenance.class::isInstance)
                .map(Provenance.class::cast)
                .toList();

        Assertions.assertEquals(1, provenances.size(),
                "setBundleUsingId must merge onto the same actor's Provenance from an earlier setBundle call, not create a second one");
        Assertions.assertEquals(2, provenances.get(0).getTarget().size());
    }

    @Test
    void testSetBundle() {
    }

    @Test
    void setCreatedBy() {
        Bundle bundle = new Bundle();
        ProvenanceDTO actorA = new ProvenanceDTO();
        actorA.setUserId("67");
        actorA.setOrganizationId("11");

        ProvenanceDTO actorB = new ProvenanceDTO();
        actorB.setUserId("99");
        actorB.setOrganizationId("22");

        fhirUtils.setCreatedBy("Observation/1", bundle, actorA, Bundle.HTTPVerb.POST);
        fhirUtils.setCreatedBy("Observation/2", bundle, actorA, Bundle.HTTPVerb.POST);
        fhirUtils.setCreatedBy("Patient/3", bundle, actorA, Bundle.HTTPVerb.PUT);
        fhirUtils.setCreatedBy("Encounter/4", bundle, actorB, Bundle.HTTPVerb.POST);

        List<Provenance> provenances = bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Provenance.class::isInstance)
                .map(Provenance.class::cast)
                .toList();

        Assertions.assertEquals(2, provenances.size(), "writes from the same actor should merge onto one Provenance");

        Provenance actorAProvenance = provenances.stream()
                .filter(provenance -> "Practitioner/67".equals(provenance.getAgent().get(0).getWho().getReference()))
                .findFirst().orElseThrow();
        Assertions.assertEquals(3, actorAProvenance.getTarget().size(),
                "all three actor-A writes should land as targets on the same Provenance");

        Provenance actorBProvenance = provenances.stream()
                .filter(provenance -> "Practitioner/99".equals(provenance.getAgent().get(0).getWho().getReference()))
                .findFirst().orElseThrow();
        Assertions.assertEquals(1, actorBProvenance.getTarget().size(),
                "a different actor must not merge onto actor A's Provenance");
    }

    @Test
    void getIdFromHistoryUrl() {
    }

    @Test
    void getIdFromReference() {
    }

    @Test
    void getIdFromResourceUrl() {
    }

    @Test
    void getUniqueId() {
    }

    @Test
    void getFhirCodes() {
    }

    @Test
    void initiateCodesMap() {
    }

    @Test
    void initiateMap() {
    }

    @Test
    void getCodeDetails() {
    }

    @Test
    void getFhirBaseUrl() {
    }

    @Test
    void setCodes() {
    }

    @Test
    void buildClinicalStatus_active() {
        CodeableConcept result = fhirUtils.buildClinicalStatus(true);

        Assertions.assertEquals(Constants.CLINCAL_STATUS_CODE_ACTIVE, result.getCodingFirstRep().getCode());
        Assertions.assertEquals(Constants.CONDITION_CLINCAL_STATUS_SYSTEM, result.getCodingFirstRep().getSystem());
        Assertions.assertEquals(Constants.CLINCAL_STATUS_DISPLAY_ACTIVE, result.getCodingFirstRep().getDisplay());
        Assertions.assertEquals(FhirConstants.ACTIVE, result.getText());
    }

    @Test
    void buildClinicalStatus_inactive() {
        CodeableConcept result = fhirUtils.buildClinicalStatus(false);

        Assertions.assertEquals(Constants.CLINCAL_STATUS_CODE_INACTIVE, result.getCodingFirstRep().getCode());
        Assertions.assertEquals(Constants.CONDITION_CLINCAL_STATUS_SYSTEM, result.getCodingFirstRep().getSystem());
        Assertions.assertEquals(Constants.CLINCAL_STATUS_DISPLAY_INACTIVE, result.getCodingFirstRep().getDisplay());
        Assertions.assertEquals(FhirConstants.INACTIVE, result.getText());
    }

    @Test
    void getText() {
    }

    @Test
    void getFhirDateString() {
    }

    @Test
    void testToString() {
    }

    @Test
    void createCodeableConcept() {
    }

    @Test
    void convertPregnancyType() {
    }

    @Test
    void getFhirIdentifierUrl() {
        String originalField = (String) ReflectionTestUtils.getField(FhirUtils.class, "fhirIdentifierUrl");
        try {
            // Seeded/injected value present -> returned as-is.
            ReflectionTestUtils.setField(FhirUtils.class, "fhirIdentifierUrl", "http://mdtlabs.com/");
            Assertions.assertEquals("http://mdtlabs.com/", FhirUtils.getFhirIdentifierUrl());

            // A blank injection must NOT clear an already-resolved value (regression guard for the
            // null-identifier bug: empty config should never wipe the env-resolved base).
            ReflectionTestUtils.invokeMethod(fhirUtils, "setFhirIdentifierUrl", "");
            Assertions.assertEquals("http://mdtlabs.com/", FhirUtils.getFhirIdentifierUrl());

            // A non-blank injection overrides.
            ReflectionTestUtils.invokeMethod(fhirUtils, "setFhirIdentifierUrl", "http://override/");
            Assertions.assertEquals("http://override/", FhirUtils.getFhirIdentifierUrl());
        } finally {
            ReflectionTestUtils.setField(FhirUtils.class, "fhirIdentifierUrl", originalField);
        }
    }

    @Test
    void resolveConfiguredIdentifierUrl_prefersSystemPropertyOverEnv() {
        String originalProperty = System.getProperty("app.fhir-identifier-url");
        try {
            System.setProperty("app.fhir-identifier-url", "http://from-property/");
            // Resolves from a source available at class-load (independent of Spring bean-init order),
            // which is what keeps FhirIdentifierConstants.BASE_URL from freezing to null.
            Assertions.assertEquals("http://from-property/", FhirUtils.resolveConfiguredIdentifierUrl());
        } finally {
            if (originalProperty == null) {
                System.clearProperty("app.fhir-identifier-url");
            } else {
                System.setProperty("app.fhir-identifier-url", originalProperty);
            }
        }
    }

    @Test
    void partitionSplitsIntoChunksOfAtMostChunkSize() {
        List<String> ids = List.of("1", "2", "3", "4", "5", "6", "7");

        List<List<String>> chunks = FhirUtils.partition(ids, 3);

        // Last chunk carries the remainder; order and membership are preserved end to end.
        Assertions.assertEquals(3, chunks.size());
        Assertions.assertEquals(List.of("1", "2", "3"), chunks.get(0));
        Assertions.assertEquals(List.of("4", "5", "6"), chunks.get(1));
        Assertions.assertEquals(List.of("7"), chunks.get(2));
        Assertions.assertEquals(ids, chunks.stream().flatMap(List::stream).toList());
    }

    @Test
    void partitionSplitsEvenlyWhenSizeIsAnExactMultiple() {
        List<List<String>> chunks = FhirUtils.partition(List.of("1", "2", "3", "4"), 2);

        Assertions.assertEquals(2, chunks.size());
        Assertions.assertEquals(List.of("1", "2"), chunks.get(0));
        Assertions.assertEquals(List.of("3", "4"), chunks.get(1));
    }

    @Test
    void partitionReturnsSingleChunkWhenChunkSizeExceedsSize() {
        List<List<String>> chunks = FhirUtils.partition(List.of("1", "2"), 25);

        Assertions.assertEquals(1, chunks.size());
        Assertions.assertEquals(List.of("1", "2"), chunks.getFirst());
    }

    @Test
    void partitionReturnsNoChunksForEmptyOrNullIds() {
        // A caller's for-each simply does not run, so no request is issued for an empty id list.
        Assertions.assertTrue(FhirUtils.partition(List.of(), 25).isEmpty());
        Assertions.assertTrue(FhirUtils.partition(null, 25).isEmpty());
    }

    @Test
    void partitionRejectsNonPositiveChunkSize() {
        List<String> ids = List.of("1", "2");

        // Zero would loop forever and a negative size would index backwards.
        Assertions.assertThrows(IllegalArgumentException.class, () -> FhirUtils.partition(ids, 0));
        Assertions.assertThrows(IllegalArgumentException.class, () -> FhirUtils.partition(ids, -1));
    }

    @Test
    void partitionReturnsChunksIndependentOfTheSourceList() {
        List<String> ids = new ArrayList<>(List.of("1", "2", "3"));

        List<List<String>> chunks = FhirUtils.partition(ids, 2);
        ids.clear();

        // Copies, not subList views - clearing the source must not empty an already-returned chunk.
        Assertions.assertEquals(List.of("1", "2"), chunks.get(0));
        Assertions.assertEquals(List.of("3"), chunks.get(1));
    }

    @Test
    void hasEarlierVersionsIsFalseOnlyForTheFirstVersion() {
        // versionId 1 means the resource has never been updated, so a _history request cannot find an
        // earlier state and is skipped.
        Assertions.assertFalse(FhirUtils.hasEarlierVersions(encounterWithVersion("1")));
        Assertions.assertTrue(FhirUtils.hasEarlierVersions(encounterWithVersion("2")));
        Assertions.assertTrue(FhirUtils.hasEarlierVersions(encounterWithVersion("17")));
    }

    @Test
    void hasEarlierVersionsFallsBackToTrueWhenVersionIsUnusable() {
        // Unknown version must still fall through to _history rather than silently drop the resource.
        Assertions.assertTrue(FhirUtils.hasEarlierVersions(null));
        Assertions.assertTrue(FhirUtils.hasEarlierVersions(new Encounter()));
        Assertions.assertTrue(FhirUtils.hasEarlierVersions(encounterWithVersion("not-a-number")));
    }

    @Test
    void markLastServiceDateAddsExtensionWhenMissing() {
        Patient patient = new Patient();

        fhirUtils.markLastServiceDate(patient);

        List<Extension> extensions = patient.getExtensionsByUrl(FhirIdentifierConstants.EXTENSION_LAST_SERVICE_DATE);
        Assertions.assertEquals(1, extensions.size());
        Assertions.assertInstanceOf(DateTimeType.class, extensions.getFirst().getValue());
    }

    @Test
    void markLastServiceDateUpdatesExistingExtensionWithoutAddingAnother() {
        Patient patient = new Patient();
        DateTimeType original = new DateTimeType(new Date(0));
        patient.addExtension(FhirIdentifierConstants.EXTENSION_LAST_SERVICE_DATE, original);

        fhirUtils.markLastServiceDate(patient);

        List<Extension> extensions = patient.getExtensionsByUrl(FhirIdentifierConstants.EXTENSION_LAST_SERVICE_DATE);
        Assertions.assertEquals(1, extensions.size());
        Date updated = ((DateTimeType) extensions.getFirst().getValue()).getValue();
        Assertions.assertTrue(updated.after(original.getValue()));
    }

    private Encounter encounterWithVersion(String versionId) {
        Encounter encounter = new Encounter();
        encounter.setMeta(new Meta().setVersionId(versionId));
        return encounter;
    }
}