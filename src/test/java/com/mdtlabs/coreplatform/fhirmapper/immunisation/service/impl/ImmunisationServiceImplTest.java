package com.mdtlabs.coreplatform.fhirmapper.immunisation.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Immunization;
import org.hl7.fhir.r4.model.Observation;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ChildVaccinationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

/**
 * <p>
 * Tests for the CHILD_IMMUNIZATION-assessment building blocks added to
 * ImmunisationServiceImpl: addImmunizationEntry and addImmunizationSummaryObservation.
 * </p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ImmunisationServiceImplTest {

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
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequestForCurrentUser(invocation.getArgument(0)))
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0),
                        invocation.getArgument(1)))
                .when(restApiUtil).getAllPages(anyString(), any());
    }

    @InjectMocks
    private ImmunisationServiceImpl immunisationService;

    @Mock
    private PatientService patientService;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private RestApiUtil restApiUtil;

    @Test
    void addImmunizationEntry_Vaccinated_BuildsCompletedImmunizationAndTracksName() {
        Bundle bundle = new Bundle();
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        List<String> vaccinatedDose = new ArrayList<>();
        List<String> missedDose = new ArrayList<>();
        Date vaccinatedDate = new Date();

        ChildVaccinationDTO vaccination = new ChildVaccinationDTO();
        vaccination.setVaccineName("BCG");
        vaccination.setStatus(Constants.VACCINATED);
        vaccination.setVaccinatedDate(vaccinatedDate);

        when(fhirUtils.getUniqueId()).thenReturn("uuid-1");

        immunisationService.addImmunizationEntry(bundle, provenanceDTO, "Encounter/1", "Patient/1",
                vaccination, vaccinatedDose, missedDose);

        ArgumentCaptor<Immunization> captor = ArgumentCaptor.forClass(Immunization.class);
        verify(fhirUtils).setBundle(anyString(), anyString(), eq(Bundle.HTTPVerb.POST), captor.capture(),
                eq(bundle), eq(provenanceDTO));

        Immunization immunization = captor.getValue();
        Assertions.assertEquals(Immunization.ImmunizationStatus.COMPLETED, immunization.getStatus());
        Assertions.assertEquals("Encounter/1", immunization.getEncounter().getReference());
        Assertions.assertEquals("Patient/1", immunization.getPatient().getReference());
        Assertions.assertEquals("BCG", immunization.getVaccineCode().getCodingFirstRep().getCode());
        Assertions.assertEquals(vaccinatedDate, ((DateTimeType) immunization.getOccurrence()).getValue());
        Assertions.assertFalse(immunization.hasStatusReason());
        Assertions.assertEquals(List.of("BCG"), vaccinatedDose);
        Assertions.assertTrue(missedDose.isEmpty());
    }

    @Test
    void addImmunizationEntry_Missed_BuildsEnteredInErrorImmunizationWithStatusReason() {
        Bundle bundle = new Bundle();
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        List<String> vaccinatedDose = new ArrayList<>();
        List<String> missedDose = new ArrayList<>();

        ChildVaccinationDTO vaccination = new ChildVaccinationDTO();
        vaccination.setVaccineName("OPV-1");
        vaccination.setStatus(Constants.MISSED);
        vaccination.setReason("Child was sick on scheduled date");

        when(fhirUtils.getUniqueId()).thenReturn("uuid-2");

        immunisationService.addImmunizationEntry(bundle, provenanceDTO, "Encounter/1", "Patient/1",
                vaccination, vaccinatedDose, missedDose);

        ArgumentCaptor<Immunization> captor = ArgumentCaptor.forClass(Immunization.class);
        verify(fhirUtils).setBundle(anyString(), anyString(), eq(Bundle.HTTPVerb.POST), captor.capture(),
                eq(bundle), eq(provenanceDTO));

        Immunization immunization = captor.getValue();
        Assertions.assertEquals(Immunization.ImmunizationStatus.ENTEREDINERROR, immunization.getStatus());
        Assertions.assertEquals("OPV-1", immunization.getVaccineCode().getCodingFirstRep().getCode());
        Assertions.assertEquals("Child was sick on scheduled date",
                immunization.getStatusReason().getCodingFirstRep().getCode());
        Assertions.assertFalse(immunization.hasOccurrence());
        Assertions.assertEquals(List.of("OPV-1"), missedDose);
        Assertions.assertTrue(vaccinatedDose.isEmpty());
    }

    @Test
    void addImmunizationEntry_MissedWithoutReason_NoStatusReasonSet() {
        Bundle bundle = new Bundle();
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        List<String> vaccinatedDose = new ArrayList<>();
        List<String> missedDose = new ArrayList<>();

        ChildVaccinationDTO vaccination = new ChildVaccinationDTO();
        vaccination.setVaccineName("IPV-1");
        vaccination.setStatus(Constants.MISSED);

        when(fhirUtils.getUniqueId()).thenReturn("uuid-3");

        immunisationService.addImmunizationEntry(bundle, provenanceDTO, "Encounter/1", "Patient/1",
                vaccination, vaccinatedDose, missedDose);

        ArgumentCaptor<Immunization> captor = ArgumentCaptor.forClass(Immunization.class);
        verify(fhirUtils).setBundle(anyString(), anyString(), eq(Bundle.HTTPVerb.POST), captor.capture(),
                eq(bundle), eq(provenanceDTO));

        Assertions.assertFalse(captor.getValue().hasStatusReason());
        Assertions.assertEquals(List.of("IPV-1"), missedDose);
    }

    @Test
    void addImmunizationSummaryObservation_BuildsObservationAndForwardsVaccinatedMissedLists() {
        Bundle bundle = new Bundle();
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setMemberId("500712");
        encounterDetailsDTO.setProvenance(new ProvenanceDTO());
        List<String> vaccinatedDose = List.of("BCG");
        List<String> missedDose = List.of("OPV-1");

        when(fhirUtils.getUniqueId()).thenReturn("uuid-4");

        immunisationService.addImmunizationSummaryObservation(bundle, "Encounter/1", "Patient/1",
                encounterDetailsDTO, vaccinatedDose, missedDose);

        ArgumentCaptor<Observation> captor = ArgumentCaptor.forClass(Observation.class);
        verify(fhirUtils).setBundle(anyString(), anyString(), eq(Bundle.HTTPVerb.POST), captor.capture(),
                eq(bundle), eq(encounterDetailsDTO.getProvenance()));

        Observation observation = captor.getValue();
        Assertions.assertEquals("Patient/1", observation.getSubject().getReference());
        Assertions.assertEquals("Encounter/1", observation.getEncounter().getReference());
        Assertions.assertEquals("RelatedPerson/500712", observation.getPerformerFirstRep().getReference());

        verify(fhirAssessmentMapper).createObservationComponent(same(observation), eq(vaccinatedDose),
                eq(Constants.KEY_VACCINATED));
        verify(fhirAssessmentMapper).createObservationComponent(same(observation), eq(missedDose),
                eq(Constants.KEY_MISSED_VACCINE));
    }
}
