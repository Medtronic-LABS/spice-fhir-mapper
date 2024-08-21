package com.mdtlabs.coreplatform.fhirmapper.patientvisit.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientVisitDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.patientvisit.service.PatientVisitService;

/**
 * <p>
 * This class is a service class to perform operation on Patient visit.
 * </p>
 *
 * @author Karthick M created on Aug 19, 2024
 */
@Service
public class PatientVisitServiceImpl implements PatientVisitService {

    private FhirUtils fhirUtils;

    private RestApiUtil restApiUtil;

    @Autowired
    public PatientVisitServiceImpl(FhirUtils fhirUtils, RestApiUtil restApiUtil) {
        this.fhirUtils = fhirUtils;
        this.restApiUtil = restApiUtil;
    }

    private static final String  VISIT_ENCOUNTER = "Encounter?subject=Patient/%s&identifier=%s|%s&date=%s";

    /**
     * {@inheritDoc}
     */
    public Map<String, String> createPatientVisit(PatientVisitDTO patientVisit) {
        Bundle bundle = restApiUtil.getBatchRequest(StringUtil.concatString(VISIT_ENCOUNTER, patientVisit.getPatientReference(), 
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.MEDICAL_REVIEW_VISIT_ENCOUNTER_TYPE, DateUtil.getStartOfDay()));

        if (bundle.getEntry().isEmpty()) {
            String uuid = fhirUtils.getUniqueId();
            String id = StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                    Constants.FORWARD_SLASH,
                    Constants.FHIR_BASE_URL,
                    uuid);
            Encounter encounter = new Encounter();
            Date visitDate = new Date();
            Period period = new Period();
            period.setStart(visitDate);
            period.setEnd(DateUtil.addDate(visitDate, 1));
            encounter.setPeriod(period);
            encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.MEDICAL_REVIEW_VISIT_ENCOUNTER_TYPE);

            encounter.setServiceProvider(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                Constants.FORWARD_SLASH, patientVisit.getProvenance().getOrganizationId())));
            encounter.setStatus(Encounter.EncounterStatus.INPROGRESS);

            if (!Objects.isNull(patientVisit.getLatitude()) && !Objects.isNull(patientVisit.getLongitude())) {
                Encounter.EncounterLocationComponent component = new Encounter.EncounterLocationComponent();
                Location location = new Location();
                location.getPosition().setLatitude(patientVisit.getLatitude());
                location.getPosition().setLongitude(patientVisit.getLongitude());
                component.setLocation(new Reference(location));
                encounter.addLocation(component);
            }
            fhirUtils.setBundle(id,
                    StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                    Bundle.HTTPVerb.POST,
                    encounter,
                    bundle,
                    patientVisit.getProvenance());
            ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirUtils.getFhirBaseUrl(), restApiUtil.constructRequestEntity(bundle));
            Map<String, List<String>> fhirResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
            return Map.of(Constants.ID, fhirResponse.get(String.valueOf(ResourceType.Encounter)).getFirst());

        } else {
            Encounter encounter = (Encounter) bundle.getEntry().getFirst().getResource();
            return Map.of(Constants.ID, encounter.getId());
        }   
    } 
}
