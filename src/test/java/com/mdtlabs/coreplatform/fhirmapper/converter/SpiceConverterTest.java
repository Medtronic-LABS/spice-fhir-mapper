package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioMetricsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.fhir.SearchPersonDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.pregnancy.PregnancyAncDTO;

import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.HashMap;
import java.util.Map;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SpiceConverterTest {

    @InjectMocks
    SpiceConverter spiceConverter;

    @Test
    void setHeightDetailsTest() {
        Observation observation = TestDataProvider.getHeightObservation();
        BioMetricsDTO bioMetricsDTO = new BioMetricsDTO();

        spiceConverter.setHeightDetails(observation, bioMetricsDTO);

        //Assertions
        Assertions.assertEquals(observation.getValueQuantity().getValue().doubleValue(),
                bioMetricsDTO.getHeight());
    }

    @Test
    void setWeightDetailsTest() {
        Observation observation = TestDataProvider.getWeightObservation();
        BioMetricsDTO bioMetricsDTO = new BioMetricsDTO();

        spiceConverter.setWeightDetails(observation, bioMetricsDTO);

        //Assertions
        Assertions.assertEquals(observation.getValueQuantity().getValue().doubleValue(),
                bioMetricsDTO.getWeight());
    }

    @Test
    void setBmiDetailssetWeightDetailsTest() {
        Observation observation = TestDataProvider.getBmiObservation();
        BioMetricsDTO bioMetricsDTO = new BioMetricsDTO();

        spiceConverter.setBmiDetails(observation, bioMetricsDTO);

        //Assertions
        Assertions.assertEquals(observation.getValueQuantity().getValue().doubleValue(),
                bioMetricsDTO.getBmi());
    }

    @Test
    void setRegularSmokerDetailsTest() {
        Observation observation = TestDataProvider.getRegularSmokerObservation();
        BioMetricsDTO bioMetricsDTO = new BioMetricsDTO();

        spiceConverter.setRegularSmokerDetails(observation, bioMetricsDTO);

        //Assertions
        Assertions.assertTrue(bioMetricsDTO.getIsRegularSmoker());
    }

    @Test
    void setSuicideScreenerDetailsTest() {
        Observation observation = TestDataProvider.getSuicideScreenerObservation();
        Map<String, String> suicideDetails = new HashMap<>();

        spiceConverter.setSuicideScreenerDetails(observation, suicideDetails);

        //Assertions
        Assertions.assertEquals(observation.getComponent().size(), suicideDetails.entrySet().size());
    }

    @Test
    void setSubstanceDetailsTest() {
        Observation observation = TestDataProvider.getSubstanceAbuseObservation();
        Map<String, String> substanceDetails = new HashMap<>();

        spiceConverter.setSubstanceDetails(observation, substanceDetails);

        //Assertions
        Assertions.assertEquals(observation.getComponent().size(), substanceDetails.entrySet().size());
    }

    @Test
    void setRiskDetailsTest() {
        Observation observation = TestDataProvider.getRiskDetailsObservation();
        Map<String, String> riskDetails = new HashMap<>();

        spiceConverter.setRiskDetails(observation, riskDetails);

        //Assertions
        Assertions.assertEquals(observation.getComponent().size(), riskDetails.entrySet().size());
    }

    @Test
    void setGlucoseLogDTOTest() {
        Observation observation = TestDataProvider.getBloodGlucoseObservation();
        GlucoseLogDTO glucoseLogDTO = new GlucoseLogDTO();

        spiceConverter.setGlucoseLogDTO(observation, glucoseLogDTO);

        //Assertions
        Assertions.assertEquals(observation.getComponent().size(),
                glucoseLogDTO.getDiabetes().size() + 1);
    }

    @Test
    void setBpLogDTOTest() {
        Observation observation = TestDataProvider.getBloodPressureObservation();
        BpLogDTO bpLogDTO = new BpLogDTO();

        spiceConverter.setBpLogDTO(observation, bpLogDTO);

        //Assertions
        Assertions.assertNotNull(bpLogDTO.getBpLogDetails());
    }

    @Test
    void setBioDataDetailsTest() {
        RelatedPerson relatedPerson = TestDataProvider.getFhirRelatedPerson();
        BioMetricsDTO bioMetricsDTO = new BioMetricsDTO();
        BioDataDTO bioDataDTO = new BioDataDTO();

        spiceConverter.setBioDataDetails(relatedPerson, bioMetricsDTO, bioDataDTO);

        //Assertions
        Assertions.assertEquals(relatedPerson.getIdentifier()
                .getFirst().getValue(), bioDataDTO.getIdentityValue());
    }

    @Test
    void setPregnancyDetailsTest() {
        Observation observation = TestDataProvider.getPregnancyAncObservation();
        PregnancyAncDTO pregnancyAncDTO =  new PregnancyAncDTO();

        spiceConverter.setPregnancyDetails(observation, pregnancyAncDTO);

        //Assertions
        Assertions.assertNotNull(pregnancyAncDTO.getPregnancySymptoms().getFirst());
    }

    @Test
    void setObservationDetailsTest() {
        SearchPersonDetailsDTO personDetailsDTO = TestDataProvider.getPersonDetailsDTO();

        spiceConverter.setObservationDetails(personDetailsDTO.getBpObservation(), personDetailsDTO);
        spiceConverter.setObservationDetails(personDetailsDTO.getBgObservation(), personDetailsDTO);
        spiceConverter.setObservationDetails(personDetailsDTO.getHeightObservation(), personDetailsDTO);
        spiceConverter.setObservationDetails(personDetailsDTO.getWeightObservation(), personDetailsDTO);
        spiceConverter.setObservationDetails(personDetailsDTO.getBmiObservation(), personDetailsDTO);
        spiceConverter.setObservationDetails(personDetailsDTO.getPregnancyObservation(), personDetailsDTO);
        spiceConverter.setObservationDetails(personDetailsDTO.getRiskDetailsObservation(), personDetailsDTO);
        spiceConverter.setObservationDetails(personDetailsDTO.getRegularSmokerObservation(), personDetailsDTO);
        spiceConverter.setObservationDetails(personDetailsDTO.getSuicideScreenerObservation(), personDetailsDTO);
        spiceConverter.setObservationDetails(personDetailsDTO.getSubstanceAbuseObservation(), personDetailsDTO);

        //Assertions
        Assertions.assertNotNull(personDetailsDTO.getBpObservation());
        Assertions.assertNotNull(personDetailsDTO.getBgObservation());
        Assertions.assertNotNull(personDetailsDTO.getRiskDetailsObservation());
        Assertions.assertNotNull(personDetailsDTO.getMentalHealth());
        Assertions.assertNotNull(personDetailsDTO.getPregnancyObservation());
    }
}
