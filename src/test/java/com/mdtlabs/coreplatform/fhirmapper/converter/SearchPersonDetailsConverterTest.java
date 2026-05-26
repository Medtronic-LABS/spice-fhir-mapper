package com.mdtlabs.coreplatform.fhirmapper.converter;

import java.util.ArrayList;
import java.util.List;

import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.StringType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.fhir.SearchPersonDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SearchPersonDetailsConverterTest {

    @InjectMocks
    private SearchPersonDetailsConverter searchPersonDetailsConverter;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private SpiceConverter spiceConverter;

    @Mock
    private PregnancyConverter pregnancyConverter;

    @Mock
    private RestApiUtil restApiUtil;

    @Test
    void constructSearchPersonDetailsIsAssessment() {
        //given
        SearchPersonDetailsDTO searchPersonDetailsDTO = new SearchPersonDetailsDTO();
        searchPersonDetailsDTO.setRelatedPerson(null);
        searchPersonDetailsDTO.setPatient(TestDataProvider.getPatient());
        String type = "assessment";

        //then
        PatientDetailsDTO response = searchPersonDetailsConverter.constructSearchPersonDetails(searchPersonDetailsDTO, type);
        Assertions.assertNotNull(response);
    }

//    @Test
    void constructSearchPersonDetails() {
        //given
        SearchPersonDetailsDTO searchPersonDetailsDTO = new SearchPersonDetailsDTO();
        searchPersonDetailsDTO.setRelatedPerson(TestDataProvider.getRelatedPerson());
        String type = "assessment";
        searchPersonDetailsDTO.setPatient(TestDataProvider.getPatient());

        //then
        PatientDetailsDTO response = searchPersonDetailsConverter.constructSearchPersonDetails(searchPersonDetailsDTO, type);
        Assertions.assertNotNull(response);
    }

    @Test
    void constructSearchPersonDetailsIsDispense() {
        //given
        SearchPersonDetailsDTO searchPersonDetailsDTO = new SearchPersonDetailsDTO();
        searchPersonDetailsDTO.setRelatedPerson(null);
        String type = "isDispense";
        searchPersonDetailsDTO.setPatient(TestDataProvider.getPatient());

        //then
        PatientDetailsDTO response = searchPersonDetailsConverter.constructSearchPersonDetails(searchPersonDetailsDTO, type);
        Assertions.assertNotNull(response);
    }

    @Test
    void convertToPatientDetails() {
        //given
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        List<StringType> theGiven = new ArrayList<>();
        theGiven.add(new StringType("John"));
        theGiven.add(new StringType("Doe"));
        relatedPerson.getName().getFirst().setGiven(theGiven);
        relatedPerson.getAddress().getFirst().setText("Village");
        PatientDetailsDTO patientDTO = new PatientDetailsDTO();

        //then
        searchPersonDetailsConverter.convertToPatientDetails(relatedPerson, patientDTO);
    }
    @Test
    void setBpLogDetails_mapsBpLogFromObservation() {
        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        Observation observation = TestDataProvider.getBloodPressureObservation();

        doAnswer(invocation -> {
            BpLogDTO bpLogDTO = invocation.getArgument(1);
            bpLogDTO.setAvgSystolic(120d);
            bpLogDTO.setAvgDiastolic(80d);
            return null;
        }).when(spiceConverter).setBpLogDTO(any(Observation.class), any(BpLogDTO.class));

        ReflectionTestUtils.invokeMethod(searchPersonDetailsConverter, "setBpLogDetails",
                patientDetailsDTO, observation);

        Assertions.assertEquals(120d, patientDetailsDTO.getAvgSystolic());
        Assertions.assertEquals(80d, patientDetailsDTO.getAvgDiastolic());
        Assertions.assertEquals("120/80", patientDetailsDTO.getAvgBloodPressure());
    }

    @Test
    void setBpLogDetails_zeroAverages_skipsAvgBloodPressure() {
        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        Observation observation = TestDataProvider.getBloodPressureObservation();

        doAnswer(invocation -> null).when(spiceConverter).setBpLogDTO(any(Observation.class), any(BpLogDTO.class));

        ReflectionTestUtils.invokeMethod(searchPersonDetailsConverter, "setBpLogDetails",
                patientDetailsDTO, observation);

        Assertions.assertNull(patientDetailsDTO.getAvgSystolic());
        Assertions.assertNull(patientDetailsDTO.getAvgDiastolic());
        Assertions.assertNull(patientDetailsDTO.getAvgBloodPressure());
    }

    @Test
    void setBpLogDetails_partialZeroAverages_skipsAvgBloodPressure() {
        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        Observation observation = TestDataProvider.getBloodPressureObservation();

        doAnswer(invocation -> {
            BpLogDTO bpLogDTO = invocation.getArgument(1);
            bpLogDTO.setAvgSystolic(120d);
            return null;
        }).when(spiceConverter).setBpLogDTO(any(Observation.class), any(BpLogDTO.class));

        ReflectionTestUtils.invokeMethod(searchPersonDetailsConverter, "setBpLogDetails",
                patientDetailsDTO, observation);

        Assertions.assertNull(patientDetailsDTO.getAvgSystolic());
        Assertions.assertNull(patientDetailsDTO.getAvgDiastolic());
        Assertions.assertNull(patientDetailsDTO.getAvgBloodPressure());
    }
}