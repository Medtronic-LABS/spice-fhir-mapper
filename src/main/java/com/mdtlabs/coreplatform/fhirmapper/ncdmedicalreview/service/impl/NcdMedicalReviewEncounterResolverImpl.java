package com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.impl;

import java.util.Optional;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.NcdMedicalReviewEncounterResolver;

/**
 * <p>
 * {@inheritDoc}
 * </p>
 *
 * <p>
 * Depends only on leaf beans ({@link FhirUtils}, {@link RestApiUtil},
 * {@link EncounterConverter}) so it can be injected into Assessment,
 * Investigation, Prescription and NcdMedicalReview services alike without
 * introducing a circular Spring bean dependency.
 * </p>
 */
@Service
public class NcdMedicalReviewEncounterResolverImpl implements NcdMedicalReviewEncounterResolver {

    private final FhirUtils fhirUtils;

    private final RestApiUtil restApiUtil;

    private final EncounterConverter encounterConverter;

    @Autowired
    public NcdMedicalReviewEncounterResolverImpl(FhirUtils fhirUtils, RestApiUtil restApiUtil,
                                                 EncounterConverter encounterConverter) {
        this.fhirUtils = fhirUtils;
        this.restApiUtil = restApiUtil;
        this.encounterConverter = encounterConverter;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResolvedEncounter resolveOrBuild(String visitId, String patientReference, String memberReference,
                                            String villageId, ProvenanceDTO provenance) {
        Optional<Encounter> existingEncounter = findExisting(visitId);
        if (existingEncounter.isPresent()) {
            return new ResolvedEncounter(existingEncounter.get(), false);
        }
        Encounter encounter = encounterConverter.createEncounter(patientReference, memberReference,
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE,
                provenance, villageId);
        encounter.setPartOf(fhirUtils.getReferenceUrl(ResourceType.Encounter, visitId));
        return new ResolvedEncounter(encounter, true);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<String> findExistingEncounterId(String visitId) {
        return findExisting(visitId).map(Encounter::getIdPart);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getConditionalCreateMatchUrl(String visitId) {
        return String.format(Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_MATCH_URL, visitId,
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE);
    }

    private Optional<Encounter> findExisting(String visitId) {
        Bundle bundle = restApiUtil.getBatchRequest(String.format(Constants.GET_NCD_MEDICAL_REVIEW_ENCOUNTER_BY_VISIT,
                visitId, FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE));
        if (!bundle.isEmpty() && !bundle.getEntry().isEmpty()) {
            return Optional.of((Encounter) bundle.getEntry().getFirst().getResource());
        }
        return Optional.empty();
    }
}
