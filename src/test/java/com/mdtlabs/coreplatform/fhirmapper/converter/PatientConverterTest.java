package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioMetricsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Patient;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Date;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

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
        BioMetricsDTO bioMetricsDTO = TestDataProvider.getBioMetricsDTO();
        BioDataDTO bioDataDTO = TestDataProvider.getBioData();
        Patient patient = null;

        // when
        when(commonConverter.getFhirPhoneNumberCategory(anyString())).thenReturn(ContactPoint.ContactPointUse.TEMP);
        when(commonConverter.createHumanName(bioDataDTO.getFirstName(),
                bioDataDTO.getMiddleName(), bioDataDTO.getLastName())).thenReturn(new HumanName());

        Patient response = patientConverter.createPatient(patient, bioDataDTO, bioMetricsDTO, new Date());
        Assertions.assertNotNull(response);
    }

    @Test
    void createPatientTestWithNullDob() {
        BioMetricsDTO bioMetricsDTO = TestDataProvider.getBioMetricsDTO();
        BioDataDTO bioDataDTO = TestDataProvider.getBioData();
        Patient patient = null;

        // set
        bioMetricsDTO.setDateOfBirth(null);
        bioMetricsDTO.setGender(TestConstants.TEXT);

        // when
        when(commonConverter.getFhirPhoneNumberCategory(anyString())).thenReturn(ContactPoint.ContactPointUse.TEMP);
        when(commonConverter.createHumanName(bioDataDTO.getFirstName(),
                bioDataDTO.getMiddleName(), bioDataDTO.getLastName())).thenReturn(new HumanName());

        Patient response = patientConverter.createPatient(patient, bioDataDTO, bioMetricsDTO, new Date());
        Assertions.assertNotNull(response);
    }

    @Test
    void convertToPatientDetails() {
        Patient patient = TestDataProvider.getPatient();

        PatientDetailsDTO patientDTO = new PatientDetailsDTO();

        when(fhirUtils.getIdFromReference(any())).thenReturn("1234");
        PatientDetailsDTO result = patientConverter.convertToPatientDetails(patient, patientDTO);
        Assertions.assertEquals(TestConstants.FIRST_NAME, result.getFirstName());
        Assertions.assertEquals(TestConstants.LAST_NAME, result.getLastName());
        Assertions.assertTrue(result.getIsActive());
        Assertions.assertEquals(TestConstants.TWO_STR, result.getId());
        Assertions.assertEquals(TestConstants.MALE, result.getGender().toLowerCase());
        Assertions.assertNotNull(result.getBirthDate());
    }

}
