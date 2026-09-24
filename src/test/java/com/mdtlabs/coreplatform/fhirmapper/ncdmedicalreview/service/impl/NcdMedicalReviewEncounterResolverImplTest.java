package com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ResourceType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.NcdMedicalReviewEncounterResolver.ResolvedEncounter;

@ExtendWith(MockitoExtension.class)
class NcdMedicalReviewEncounterResolverImplTest {

    /**
     * Production code that needs a complete result set calls a {@code getAllPages*} variant, which
     * pages the same FHIR search rather than issuing a different one. Delegating each variant to its
     * unpaged counterpart keeps every URL stub in this class meaningful without having to write it
     * twice, and preserves the district scoping the unpaged call had. Paging itself is covered by
     * {@code RestApiUtilTest}.
     */
    @BeforeEach
    void stubPagedFhirFetch() {
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0)))
                .when(restApiUtil).getAllPages(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequestForCurrentUser(invocation.getArgument(0)))
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0),
                        invocation.getArgument(1)))
                .when(restApiUtil).getAllPages(anyString(), any());
    }

    @InjectMocks
    private NcdMedicalReviewEncounterResolverImpl resolver;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private EncounterConverter encounterConverter;

    @Test
    void resolveOrBuild_existingEncounter_advancesPeriodWhenProvenanceHasNewerVisitDate() {
        Date olderVisit = Date.from(Instant.now().minus(90, ChronoUnit.DAYS));
        Date newerVisit = Date.from(Instant.now().minus(70, ChronoUnit.DAYS));

        Encounter existing = new Encounter();
        existing.setId("ncd-1");
        existing.setPeriod(new Period().setStart(olderVisit).setEnd(olderVisit));

        Bundle existingBundle = new Bundle();
        existingBundle.addEntry().setResource(existing);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(existingBundle);

        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setModifiedDate(newerVisit);

        ResolvedEncounter resolved = resolver.resolveOrBuild("visit-1", "patient-1", "member-1",
                "village-1", null, provenance);

        Assertions.assertFalse(resolved.isNew());
        Assertions.assertTrue(resolved.needsUpdate());
        Assertions.assertTrue(resolved.needsPersisting());
        Assertions.assertEquals(newerVisit, resolved.encounter().getPeriod().getStart());
        Assertions.assertEquals(newerVisit, resolved.encounter().getPeriod().getEnd());
    }

    @Test
    void resolveOrBuild_existingEncounter_doesNotRetreatPeriodWhenProvenanceIsOlder() {
        Date newerVisit = Date.from(Instant.now().minus(70, ChronoUnit.DAYS));
        Date olderVisit = Date.from(Instant.now().minus(90, ChronoUnit.DAYS));

        Encounter existing = new Encounter();
        existing.setId("ncd-1");
        existing.setPeriod(new Period().setStart(newerVisit).setEnd(newerVisit));

        Bundle existingBundle = new Bundle();
        existingBundle.addEntry().setResource(existing);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(existingBundle);

        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setModifiedDate(olderVisit);

        ResolvedEncounter resolved = resolver.resolveOrBuild("visit-1", "patient-1", "member-1",
                "village-1", null, provenance);

        Assertions.assertFalse(resolved.isNew());
        Assertions.assertFalse(resolved.needsUpdate());
        Assertions.assertEquals(newerVisit, resolved.encounter().getPeriod().getStart());
    }

    @Test
    void resolveOrBuild_newEncounter_buildsViaConverter() {
        Encounter built = new Encounter();
        built.setPeriod(new Period().setStart(new Date()).setEnd(new Date()));

        Bundle emptyFind = new Bundle();
        Bundle countBundle = new Bundle();
        countBundle.setTotal(0);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(emptyFind, countBundle);
        when(encounterConverter.createEncounter(anyString(), anyString(), anyString(), anyString(),
                any(), anyString(), isNull())).thenReturn(built);
        when(fhirUtils.getReferenceUrl(ResourceType.Encounter, "visit-1"))
                .thenReturn(new Reference("Encounter/visit-1"));

        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setModifiedDate(new Date());

        ResolvedEncounter resolved = resolver.resolveOrBuild("visit-1", "patient-1", "member-1",
                "village-1", null, provenance);

        Assertions.assertTrue(resolved.isNew());
        Assertions.assertTrue(resolved.needsPersisting());
        Assertions.assertFalse(resolved.needsUpdate());
        // No SS was supplied, so none is tagged.
        verify(encounterConverter).createEncounter(anyString(), anyString(), anyString(), anyString(),
                any(), anyString(), isNull());
    }

    @Test
    void resolveOrBuild_newEncounter_withShasthyaShebikaId_buildsViaConverter() {
        Encounter built = new Encounter();
        built.setPeriod(new Period().setStart(new Date()).setEnd(new Date()));

        Bundle emptyFind = new Bundle();
        Bundle countBundle = new Bundle();
        countBundle.setTotal(0);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(emptyFind, countBundle);
        when(encounterConverter.createEncounter(anyString(), anyString(), anyString(), anyString(),
                any(), anyString(), eq("ss-1"))).thenReturn(built);
        when(fhirUtils.getReferenceUrl(ResourceType.Encounter, "visit-1"))
                .thenReturn(new Reference("Encounter/visit-1"));

        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setModifiedDate(new Date());

        ResolvedEncounter resolved = resolver.resolveOrBuild("visit-1", "patient-1", "member-1",
                "village-1", "ss-1", provenance);

        Assertions.assertTrue(resolved.isNew());
        Assertions.assertTrue(resolved.needsPersisting());
        verify(encounterConverter).createEncounter(anyString(), anyString(), anyString(), anyString(),
                any(), anyString(), eq("ss-1"));
    }

    @Test
    void resolveOrBuild_existingEncounter_neverRetagsShasthyaShebikaId() {
        // Immutable transaction data (UHIS-2556): a later assessment on the same visit must not
        // overwrite the SS tagged when the shared ncdmedicalreview Encounter was first created.
        Date visitDate = Date.from(Instant.now().minus(70, ChronoUnit.DAYS));

        Encounter existing = new Encounter();
        existing.setId("ncd-1");
        existing.setPeriod(new Period().setStart(visitDate).setEnd(visitDate));
        existing.addIdentifier().setSystem("ss-system").setValue("original-ss");

        Bundle existingBundle = new Bundle();
        existingBundle.addEntry().setResource(existing);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(existingBundle);

        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setModifiedDate(visitDate);

        ResolvedEncounter resolved = resolver.resolveOrBuild("visit-1", "patient-1", "member-1",
                "village-1", "a-different-ss", provenance);

        Assertions.assertFalse(resolved.isNew());
        Assertions.assertEquals(1, resolved.encounter().getIdentifier().size());
        Assertions.assertEquals("original-ss", resolved.encounter().getIdentifier().getFirst().getValue());
    }
}
