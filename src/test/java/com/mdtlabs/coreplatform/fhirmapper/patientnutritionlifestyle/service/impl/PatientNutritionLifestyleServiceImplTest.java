package com.mdtlabs.coreplatform.fhirmapper.patientnutritionlifestyle.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.ResourceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientNutritionLifestyle;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientNutritionLifestyleUpdateDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.user.service.UserService;

/**
 * <p>
 *     Test class for {@link PatientNutritionLifestyleServiceImpl}
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Oct 07, 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientNutritionLifestyleServiceImplTest {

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

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirBundlePoster fhirBundlePoster;

    @Mock
    private UserService userService;

    @InjectMocks
    private PatientNutritionLifestyleServiceImpl patientNutritionLifestyleService;

    @Mock
    private PatientService patientService;

    @Test
    void addPatientNutritionLifestyle() {
        PatientNutritionLifestyle patientNutritionLifestyle = TestDataProvider.getPatientNutritionLifestyle();
        Bundle bundle = new Bundle();
        ResponseEntity<FhirResponseDTO> responseEntity = ResponseEntity.ok(new FhirResponseDTO());
        when(fhirUtils.getUniqueId()).thenReturn("unique-id");
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(Collections.singletonMap("Observation", Collections.singletonList("obs-id")));

        PatientNutritionLifestyle result = patientNutritionLifestyleService.addPatientNutritionLifestyle(patientNutritionLifestyle);

        assertEquals("obs-id", result.getId());
    }

    @Test
    void getPatientNutritionLifeStyleList() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference("patient-ref");
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(bundle);

        List<PatientNutritionLifestyle> result = patientNutritionLifestyleService.getPatientNutritionLifeStyleList(requestDTO);

        assertEquals(0, result.size());
    }

    @Test
    void getPatientNutritionLifeStyleListIsNutritionist() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference("patient-ref");
        requestDTO.setNutritionist(true);
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(bundle);

        List<PatientNutritionLifestyle> result = patientNutritionLifestyleService.getPatientNutritionLifeStyleList(requestDTO);

        assertEquals(0, result.size());
    }

    @Test
    void getPatientNutritionLifeStyleListIsNutritionHistoryRequired() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference("patient-ref");
        requestDTO.setNutritionHistoryRequired(true);
        Bundle bundle = TestDataProvider.getObservationBundle();
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(bundle);

        List<PatientNutritionLifestyle> result = patientNutritionLifestyleService.getPatientNutritionLifeStyleList(requestDTO);

        assertEquals(1, result.size());
    }

    @Test
    void getPatientNutritionLifeStyleList_nullPatientReference() {
        RequestDTO requestDTO = new RequestDTO();

        assertThrows(DataNotFoundException.class, () -> patientNutritionLifestyleService.getPatientNutritionLifeStyleList(requestDTO));
    }

    @Test
    void getNotViewedLifestyleCount() {
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(bundle);

        int result = patientNutritionLifestyleService.getNotViewedLifestyleCount(1L);

        assertEquals(0, result);
    }

    @Test
    void getNotViewedLifestyleCount_nullPatientId() {
        assertThrows(DataNotFoundException.class, () -> patientNutritionLifestyleService.getNotViewedLifestyleCount(null));
    }

    @Test
    void updatePatientNutritionLifestyle() {
        PatientNutritionLifestyleUpdateDTO patientNutritionLifestyles = new PatientNutritionLifestyleUpdateDTO();
        patientNutritionLifestyles.setLifestyles(new ArrayList<>());
        PatientNutritionLifestyle patientNutritionLifestyle = TestDataProvider.getPatientNutritionLifestyle();
        patientNutritionLifestyle.setId("obs-id");
        patientNutritionLifestyles.getLifestyles().add(patientNutritionLifestyle);
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        ResponseEntity<FhirResponseDTO> responseEntity = ResponseEntity.ok(new FhirResponseDTO());
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(bundle);
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);

        PatientNutritionLifestyleUpdateDTO result = patientNutritionLifestyleService.updatePatientNutritionLifestyle(patientNutritionLifestyles);

        assertEquals("obs-id", result.getLifestyles().getFirst().getId());
    }

    @Test
    void updatePatientNutritionLifestyleNonNull() {
        PatientNutritionLifestyleUpdateDTO patientNutritionLifestyles = new PatientNutritionLifestyleUpdateDTO();
        patientNutritionLifestyles.setIsNutritionist(true);
        patientNutritionLifestyles.setProvenance(new ProvenanceDTO());
        patientNutritionLifestyles.setAssessedBy(TestConstants.BLANK_STRING);
        patientNutritionLifestyles.setReferredBy(TestConstants.BLANK_STRING);
        patientNutritionLifestyles.setReferredDate(new Date());
        patientNutritionLifestyles.setAssessedDate(new Date());
        patientNutritionLifestyles.setMemberReference(TestConstants.BLANK_STRING);
        patientNutritionLifestyles.setPatientReference(TestConstants.BLANK_STRING);
        patientNutritionLifestyles.setLifestyles(new ArrayList<>());
        PatientNutritionLifestyle patientNutritionLifestyle = TestDataProvider.getPatientNutritionLifestyle();
        patientNutritionLifestyle.setId("obs-id");
        patientNutritionLifestyles.getLifestyles().add(patientNutritionLifestyle);
        Bundle bundle = TestDataProvider.getObservationBundle();
        ResponseEntity<FhirResponseDTO> responseEntity = ResponseEntity.ok(new FhirResponseDTO());
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(bundle);
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);

        PatientNutritionLifestyleUpdateDTO result = patientNutritionLifestyleService.updatePatientNutritionLifestyle(patientNutritionLifestyles);

        assertEquals("obs-id", result.getLifestyles().getFirst().getId());
    }

    @Test
    void updatePatientNutritionLifestyle_nullId() {
        PatientNutritionLifestyleUpdateDTO patientNutritionLifestyles = new PatientNutritionLifestyleUpdateDTO();
        patientNutritionLifestyles.setLifestyles(new ArrayList<>());
        PatientNutritionLifestyle patientNutritionLifestyle = TestDataProvider.getPatientNutritionLifestyle();
        patientNutritionLifestyle.setId(null);
        patientNutritionLifestyles.getLifestyles().add(patientNutritionLifestyle);
        assertThrows(DataNotFoundException.class, () -> patientNutritionLifestyleService.updatePatientNutritionLifestyle(patientNutritionLifestyles));
    }

    @Test
    void removePatientNutritionLifestyle() {
        PatientNutritionLifestyle patientNutritionLifestyle = TestDataProvider.getPatientNutritionLifestyle();
        patientNutritionLifestyle.setId("obs-id");
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        ResponseEntity<FhirResponseDTO> responseEntity = ResponseEntity.ok(new FhirResponseDTO());
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(bundle);
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);

        patientNutritionLifestyleService.removePatientNutritionLifestyle(patientNutritionLifestyle);

        // No exception should be thrown
    }

    @Test
    void removePatientNutritionLifestyle_nullId() {
        PatientNutritionLifestyle patientNutritionLifestyle = TestDataProvider.getPatientNutritionLifestyle();
        patientNutritionLifestyle.setId(null);

        assertThrows(DataNotFoundException.class, () -> patientNutritionLifestyleService.removePatientNutritionLifestyle(patientNutritionLifestyle));
    }

//    @Test
//    void addPatientNutritionLifestylePatientReferenceIsNull() {
//        PatientNutritionLifestyle patientNutritionLifestyle = TestDataProvider.getPatientNutritionLifestyle();
//        patientNutritionLifestyle.setPatientReference(null);
//        Bundle bundle = new Bundle();
//        Patient patient = TestDataProvider.getPatient();
//        ResponseEntity<FhirResponseDTO> responseEntity = ResponseEntity.ok(new FhirResponseDTO());
//        when(fhirUtils.getUniqueId()).thenReturn("unique-id");
//        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
//        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(Collections.singletonMap("Observation",
//                Collections.singletonList("obs-id")));
//        when(patientService.createPatientByMemberReference(patientNutritionLifestyle.getMemberReference(),
//                patientNutritionLifestyle.getProvenance(), bundle)).thenReturn(patient);
//        PatientNutritionLifestyle result = patientNutritionLifestyleService.addPatientNutritionLifestyle(patientNutritionLifestyle);
//        assertEquals("obs-id", result.getId());
//    }

    @Test
    void updatePatientNutritionLifestyleReadsEveryObservationInOneBatchedRequest() {
        PatientNutritionLifestyleUpdateDTO request = lifestyleUpdateRequest("L1", "L2", "L3");
        when(restApiUtil.getBatchRequestForCurrentUser(lifestyleByIdQuery("L1,L2,L3")))
                .thenReturn(observationBundle("L1", "L2", "L3"));
        when(fhirBundlePoster.post(any())).thenReturn(ResponseEntity.ok(new FhirResponseDTO()));

        PatientNutritionLifestyleUpdateDTO result =
                patientNutritionLifestyleService.updatePatientNutritionLifestyle(request);

        // One _id= request covers the whole update, replacing the previous request-per-lifestyle.
        verify(restApiUtil).getBatchRequestForCurrentUser(lifestyleByIdQuery("L1,L2,L3"));
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(lifestyleByIdQuery("L1"));
        // All three resolved from that single response and were queued for update.
        verify(fhirUtils, times(3)).setBundle(any(), any(), eq(Bundle.HTTPVerb.PUT), any(), any(), any());
        assertEquals(3, result.getLifestyles().size());
    }

    @Test
    void updatePatientNutritionLifestyleSkipsLifestylesWithNoObservationReturned() {
        // Skipping an id the GET did not return is long-standing behaviour and must stay non-fatal: the
        // lifestyles that were found are still updated. The service now logs the dropped ids, which the
        // batched read would otherwise make very easy to miss.
        PatientNutritionLifestyleUpdateDTO request = lifestyleUpdateRequest("L1", "MISSING");
        when(restApiUtil.getBatchRequestForCurrentUser(lifestyleByIdQuery("L1,MISSING")))
                .thenReturn(observationBundle("L1"));
        when(fhirBundlePoster.post(any())).thenReturn(ResponseEntity.ok(new FhirResponseDTO()));

        PatientNutritionLifestyleUpdateDTO result =
                patientNutritionLifestyleService.updatePatientNutritionLifestyle(request);

        // L1 is still updated; only the id with no Observation is dropped, and nothing throws.
        assertEquals(2, result.getLifestyles().size());
        verify(fhirUtils, times(1)).setBundle(any(), any(), eq(Bundle.HTTPVerb.PUT), any(), any(), any());
        verify(fhirUtils).setBundle(eq("Observation/L1"), any(), eq(Bundle.HTTPVerb.PUT), any(), any(), any());
    }

    @Test
    void updatePatientNutritionLifestyleSkipsThePostWhenNoObservationMatches() {
        PatientNutritionLifestyleUpdateDTO request = lifestyleUpdateRequest("L1");
        when(restApiUtil.getBatchRequestForCurrentUser(lifestyleByIdQuery("L1"))).thenReturn(new Bundle());

        patientNutritionLifestyleService.updatePatientNutritionLifestyle(request);

        // Nothing resolved, so nothing is queued and no transaction bundle is posted.
        verify(fhirUtils, never()).setBundle(any(), any(), any(), any(), any(), any());
        verify(fhirBundlePoster, never()).post(any());
    }

    @Test
    void updatePatientNutritionLifestyleSplitsIdsAcrossRequestsAtTheBatchSize() {
        // 26 ids exceed LIFESTYLE_BATCH_SIZE (25), so the read must split 25 + 1 instead of sending one
        // oversized _id= list.
        List<String> allIds = new ArrayList<>();
        for (int index = 1; index <= 26; index++) {
            allIds.add("L" + index);
        }
        PatientNutritionLifestyleUpdateDTO request = lifestyleUpdateRequest(allIds.toArray(new String[0]));
        List<String> firstChunk = allIds.subList(0, 25);
        String firstQuery = lifestyleByIdQuery(String.join(Constants.COMMA, firstChunk));
        String secondQuery = lifestyleByIdQuery("L26");
        when(restApiUtil.getBatchRequestForCurrentUser(firstQuery))
                .thenReturn(observationBundle(firstChunk.toArray(new String[0])));
        when(restApiUtil.getBatchRequestForCurrentUser(secondQuery)).thenReturn(observationBundle("L26"));
        when(fhirBundlePoster.post(any())).thenReturn(ResponseEntity.ok(new FhirResponseDTO()));

        patientNutritionLifestyleService.updatePatientNutritionLifestyle(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(firstQuery);
        verify(restApiUtil).getBatchRequestForCurrentUser(secondQuery);
        // All 26 resolved across the two chunks, so all 26 are queued for update.
        verify(fhirUtils, times(26)).setBundle(any(), any(), eq(Bundle.HTTPVerb.PUT), any(), any(), any());
    }

    /** Builds an update request carrying one lifestyle per supplied id. */
    private PatientNutritionLifestyleUpdateDTO lifestyleUpdateRequest(String... lifestyleIds) {
        PatientNutritionLifestyleUpdateDTO request = new PatientNutritionLifestyleUpdateDTO();
        request.setLifestyles(new ArrayList<>());
        for (String lifestyleId : lifestyleIds) {
            PatientNutritionLifestyle lifestyle = TestDataProvider.getPatientNutritionLifestyle();
            lifestyle.setId(lifestyleId);
            request.getLifestyles().add(lifestyle);
        }
        return request;
    }

    /** Bundle of Observations keyed by the ids the batched read is expected to resolve. */
    private Bundle observationBundle(String... observationIds) {
        Bundle bundle = new Bundle();
        for (String observationId : observationIds) {
            bundle.addEntry().setResource(new Observation().setId(observationId));
        }
        return bundle;
    }

    /** Mirrors the service's private LIFESTYLE_BY_ID query, formatted with {@code ids}. */
    private String lifestyleByIdQuery(String ids) {
        String lifestyleByIdQuery = ResourceType.Observation + Constants.QUESTION_MARK + Observation.SP_RES_ID
                + Constants.EQUAL_SYMBOL + Constants.STRING_FORMAT_SPECIFIER;
        return String.format(lifestyleByIdQuery, ids);
    }
}