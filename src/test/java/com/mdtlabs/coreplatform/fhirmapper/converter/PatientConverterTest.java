package com.mdtlabs.coreplatform.fhirmapper.converter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioMetricsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientConverterTest {

    @Mock
    CommonConverter commonConverter;

    @Mock
    FhirUtils fhirUtils;

    @InjectMocks
    PatientConverter patientConverter;

    @Test
    void createPatientTest() {
        TestDataProvider.init();
        BioMetricsDTO bioMetricsDTO = TestDataProvider.getBioMetricsDTO();
        BioDataDTO bioDataDTO = TestDataProvider.getBioData();
        Patient patient = null;

        // when
        TestDataProvider.getStaticMock();
        when(commonConverter.getFhirPhoneNumberCategory(anyString())).thenReturn(ContactPoint.ContactPointUse.TEMP);
        when(commonConverter.createHumanName(bioDataDTO.getFirstName(),
                bioDataDTO.getMiddleName(), bioDataDTO.getLastName(), null)).thenReturn(new HumanName());

        Patient response = patientConverter.createPatient(patient, bioDataDTO, bioMetricsDTO, new Date());
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void createPatientTestWithNullDob() {
        TestDataProvider.init();
        BioMetricsDTO bioMetricsDTO = TestDataProvider.getBioMetricsDTO();
        BioDataDTO bioDataDTO = TestDataProvider.getBioData();
        Patient patient = null;

        // set
        bioMetricsDTO.setDateOfBirth(null);
        bioMetricsDTO.setGender(TestConstants.TEXT);

        // when
        TestDataProvider.getStaticMock();
        when(commonConverter.getFhirPhoneNumberCategory(anyString())).thenReturn(ContactPoint.ContactPointUse.TEMP);
        when(commonConverter.createHumanName(bioDataDTO.getFirstName(),
                bioDataDTO.getMiddleName(), bioDataDTO.getLastName(), null)).thenReturn(new HumanName());

        Patient response = patientConverter.createPatient(patient, bioDataDTO, bioMetricsDTO, new Date());
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void convertToPatientDetails() {
        Patient patient = TestDataProvider.getPatient();

        PatientDetailsDTO patientDTO = new PatientDetailsDTO();

        when(fhirUtils.getIdFromReference(any())).thenReturn("1234");
        PatientDetailsDTO result = patientConverter.convertToPatientDetails(patient, patientDTO);
        Assertions.assertNull(result.getFirstName());
        Assertions.assertNull(result.getLastName());
        Assertions.assertTrue(result.getIsActive());
        Assertions.assertEquals(TestConstants.ONE_TWO_THREE_FOUR, result.getId());
        Assertions.assertEquals(TestConstants.MALE, result.getGender().toLowerCase());
    }

    @Test
    void mapPatient() {
        //given
        Patient patient = TestDataProvider.getPatient();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setPatientUniqueId(TestConstants.ONE_STR);
        String mapType = TestConstants.BLANK_STRING;
        HumanName humanName = new HumanName();
        humanName.setText(StringUtil.concatString(request.getBioData().getFirstName(), request.getBioData().getLastName()));

        //when
        when(commonConverter.createHumanName(request.getBioData().getFirstName(),
                request.getBioData().getMiddleName(), request.getBioData().getLastName(),
                request.getBioData().getInitial())).thenReturn(humanName);

        //then
        patientConverter.mapPatient(patient, relatedPerson, request, mapType);
    }

    @Test
    void mapPatientInheritsQrCodeFromRelatedPersonWhenRequestHasNone() {
        //given
        Patient patient = TestDataProvider.getPatient();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_QR_CODE_SYSTEM_URL)
                .setValue(TestConstants.UNIQUE_ID);
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setPatientUniqueId(TestConstants.ONE_STR);
        request.setQrCode(null);
        String mapType = TestConstants.BLANK_STRING;
        HumanName humanName = new HumanName();
        humanName.setText(StringUtil.concatString(request.getBioData().getFirstName(), request.getBioData().getLastName()));

        //when
        when(commonConverter.createHumanName(request.getBioData().getFirstName(),
                request.getBioData().getMiddleName(), request.getBioData().getLastName(),
                request.getBioData().getInitial())).thenReturn(humanName);

        //then
        patientConverter.mapPatient(patient, relatedPerson, request, mapType);
        Assertions.assertEquals(TestConstants.UNIQUE_ID, request.getQrCode());
        boolean hasQrIdentifier = patient.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.PATIENT_QR_CODE_SYSTEM_URL.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .anyMatch(TestConstants.UNIQUE_ID::equals);
        Assertions.assertTrue(hasQrIdentifier);
    }

    @Test
    void mapRelatedPerson() {
        //given
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        String mapType = TestConstants.BLANK_STRING;
        HumanName humanName = new HumanName();
        humanName.setText(StringUtil.concatString(request.getBioData().getFirstName(), request.getBioData().getLastName()));

        //when
        when(commonConverter.createHumanName(request.getBioData().getFirstName(),
                request.getBioData().getMiddleName(), request.getBioData().getLastName(),
                request.getBioData().getInitial())).thenReturn(humanName);

        //then
        patientConverter.mapRelatedPerson(relatedPerson, request, mapType);
    }

    @Test
    void mapRelatedPerson_setsBaseEntityIdIdentifierWhenPresent() {
        RelatedPerson relatedPerson = new RelatedPerson();
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setBaseEntityId("ee4f78f8-f7e3-441e-bb35-b8e8dfa3ad92-01313053888");
        HumanName humanName = new HumanName();
        humanName.setText("Test Patient");
        when(commonConverter.createHumanName(any(), any(), any(), any())).thenReturn(humanName);

        patientConverter.mapRelatedPerson(relatedPerson, request, TestConstants.BLANK_STRING);

        boolean hasBaseEntityId = relatedPerson.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .anyMatch("ee4f78f8-f7e3-441e-bb35-b8e8dfa3ad92-01313053888"::equals);
        Assertions.assertTrue(hasBaseEntityId);
    }

    @Test
    void mapRelatedPerson_updatesExistingBaseEntityIdIdentifier() {
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL)
                .setValue("old-uuid");
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.setBaseEntityId("new-uuid");
        HumanName humanName = new HumanName();
        humanName.setText("Test Patient");
        when(commonConverter.createHumanName(any(), any(), any(), any())).thenReturn(humanName);

        patientConverter.mapRelatedPerson(relatedPerson, request, TestConstants.BLANK_STRING);

        Assertions.assertEquals(1, relatedPerson.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL.equals(id.getSystem()))
                .count());
        Assertions.assertEquals("new-uuid", relatedPerson.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .orElse(null));
    }

    @Test
    void mapRelatedPerson_setsCreatorIdentifiersFromProvenance() {
        RelatedPerson relatedPerson = new RelatedPerson();
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        ProvenanceDTO provenance = request.getProvenance();
        provenance.setSpiceUserId(163L);
        provenance.setSpiceRole("NURSE");
        HumanName humanName = new HumanName();
        humanName.setText("Test Patient");
        when(commonConverter.createHumanName(any(), any(), any(), any())).thenReturn(humanName);

        patientConverter.mapRelatedPerson(relatedPerson, request, TestConstants.BLANK_STRING);

        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL.equals(id.getSystem())
                        && "163".equals(id.getValue())));
        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(id -> FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL.equals(id.getSystem())
                        && "NURSE".equals(id.getValue())));
    }

    @Test
    void mapRelatedPerson_doesNotOverwriteExistingCreatorIdentifiers() {
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.addIdentifier()
                .setSystem(FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL)
                .setValue("99");
        relatedPerson.addIdentifier()
                .setSystem(FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL)
                .setValue("PO");
        EnrollmentRequestDTO request = TestDataProvider.getEnrollmentRequestDTO();
        request.getProvenance().setSpiceUserId(163L);
        request.getProvenance().setSpiceRole("NURSE");
        HumanName humanName = new HumanName();
        humanName.setText("Test Patient");
        when(commonConverter.createHumanName(any(), any(), any(), any())).thenReturn(humanName);

        patientConverter.mapRelatedPerson(relatedPerson, request, TestConstants.BLANK_STRING);

        Assertions.assertEquals(1, relatedPerson.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL.equals(id.getSystem()))
                .count());
        Assertions.assertEquals("99", relatedPerson.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .orElse(null));
        Assertions.assertEquals("PO", relatedPerson.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .orElse(null));
    }

    @Test
    void convertToEnrollmentResponseDTO() {
        //given
        Patient patient = TestDataProvider.getPatient();
        Extension extension = new Extension(Constants.EXTENSION_EDUCATION_URL);
        List<Extension> extensions = new ArrayList<>();
        extensions.add(extension);
        patient.setExtension(extensions);
        CodeableConcept educationLevel = new CodeableConcept();
        educationLevel.addCoding(new Coding(Constants.EXTENSION_EDUCATION_URL, "bachelor", "Bachelor's Degree"));
        extension.setValue(educationLevel);
        EnrollmentResponseDTO enrollmentResponseDTO = new EnrollmentResponseDTO();

        //then
        patientConverter.convertToEnrollmentResponseDTO(patient, enrollmentResponseDTO);
    }

    @Test
    void createPatientFromRelatedPerson() {
        //given
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();

        //then
        Patient response = patientConverter.createPatientFromRelatedPerson(relatedPerson);
        Assertions.assertNotNull(response);
    }

    @Test
    void convertToPatientDetailsPatientDTO() {
        //given
        Patient patient = TestDataProvider.getPatient();
        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();

        //then
        PatientDetailsDTO result = patientConverter.convertToPatientDetails(patient, patientDetailsDTO);
        Assertions.assertNotNull(result);
    }
}
