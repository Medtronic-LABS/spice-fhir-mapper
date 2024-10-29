package com.mdtlabs.coreplatform.fhirmapper.registeration.service;

import static org.junit.Assert.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.ArrayList;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PregnancyConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.fhirmapper.registration.service.impl.RegistrationServiceImpl;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;




@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class RegistrationServiceTest {

    @InjectMocks
    private RegistrationServiceImpl registrationService;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private VitalSignsConverter vitalSignsConverter;

    @Mock
    private PregnancyConverter converter;

    @Mock
    private PatientConverter patientConverter;

    @Mock
    private CommonConverter commonConverter;

    @Mock
    private RestApiUtil restApiUtil;

    @Test
    void testRegisterPatientAndMember() {
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        Bundle memberbundle = new Bundle().setEntry(new ArrayList<>());
        Bundle patientbundle = new Bundle().setEntry(new ArrayList<>());

        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        String uniqueId = fhirUtils.getUniqueId();
        when(restApiUtil.getBatchRequest(any())).thenReturn(memberbundle);
        when(restApiUtil.getBatchRequest(any())).thenReturn(patientbundle);
        when(fhirUtils.getUniqueId()).thenReturn(uniqueId);
        when(restApiUtil.postBatchRequest(null, null)).thenReturn(responseEntity);
        when(commonConverter.createHumanName(request.getBioData().getFirstName(), request.getBioData().getMiddleName(),
                request.getBioData().getLastName())).thenReturn(new HumanName());
        when(converter.createPregnancyObservation(any(PregnancyDetailsDTO.class))).thenReturn(new Observation());

        EnrollmentResponseDTO response = registrationService.registerPatientAndMember(request);
        assertNotNull(response);
        
        request.getBioData().setMiddleName("V");
        request.getBioData().setInsuranceStatus(Boolean.FALSE);
        when(commonConverter.createHumanName(request.getBioData().getFirstName(), request.getBioData().getMiddleName(),
                request.getBioData().getLastName())).thenReturn(new HumanName());
        response = registrationService.registerPatientAndMember(request);
        assertNotNull(response);

        request.getBioData().setInsuranceId(null);
        response = registrationService.registerPatientAndMember(request);
        assertNotNull(response);

        memberbundle.addEntry(new Bundle.BundleEntryComponent().setResource(new RelatedPerson()));
        Patient patient = new Patient();
        patient.addIdentifier(new Identifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
        .setValue(Constants.ENROLLED));
        patient.addName(new HumanName().setText(""));
        when(restApiUtil.getBatchRequest(any())).thenReturn(memberbundle);
        when(restApiUtil.getBatchRequest(any())).thenReturn(patientbundle);
        response = registrationService.registerPatientAndMember(request);
        assertNotNull(response);
    }

}
