package com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.impl;

import java.util.Date;
import java.util.Objects;
import java.util.Optional;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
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
                                            String villageId, String shasthyaShebikaId, ProvenanceDTO provenance) {
        Optional<Encounter> existingEncounter = findExisting(visitId);
        if (existingEncounter.isPresent()) {
            Encounter encounter = existingEncounter.get();
            boolean needsUpdate = applyNewerVisitDate(encounter, provenance);
            return new ResolvedEncounter(encounter, false, needsUpdate);
        }
        Encounter encounter = encounterConverter.createEncounter(patientReference, memberReference,
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE,
                provenance, villageId, shasthyaShebikaId);
        encounter.setPartOf(fhirUtils.getReferenceUrl(ResourceType.Encounter, visitId));
        // Centralized here, not in a specific caller: Assessment (BP/glucose log), Investigation,
        // Prescription and NcdMedicalReview services can all be the one that first creates this
        // shared Encounter for a visit, so this must be set wherever the Encounter is actually built.
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.NCD_IS_INITIAL_REVIEW_SYSTEM_URL)
                .setValue(String.valueOf(isFirstNcdMedicalReviewForPatient(memberReference)));
        return new ResolvedEncounter(encounter, true);
    }

    /**
     * Advances {@code Encounter.period} when provenance carries a strictly later visit date than
     * the one already stored. Tele Support Last Visit Date / Missed Visit bucketing read this
     * period.start, so a later Nurse Follow-up that reuses the same visit must refresh it —
     * otherwise the first follow-up's date sticks forever while Next Visit Date alone updates.
     *
     * @return {@code true} when period was changed and the Encounter must be PUT
     */
    private boolean applyNewerVisitDate(Encounter encounter, ProvenanceDTO provenance) {
        if (Objects.isNull(provenance) || Objects.isNull(provenance.getModifiedDate())) {
            return false;
        }
        Date newVisitDate = provenance.getModifiedDate();
        Date currentStart = encounter.hasPeriod() && encounter.getPeriod().hasStart()
                ? encounter.getPeriod().getStart()
                : null;
        if (Objects.nonNull(currentStart) && !newVisitDate.after(currentStart)) {
            return false;
        }
        Period period = encounter.hasPeriod() ? encounter.getPeriod() : new Period();
        period.setStart(newVisitDate);
        period.setEnd(newVisitDate);
        encounter.setPeriod(period);
        return true;
    }

    /**
     * True if the patient has no ncdmedicalreview Encounter yet — i.e. the Encounter being built here
     * is their first-ever NCD medical review. Computed once, at creation time, since it's a historical
     * fact about this Encounter that doesn't change later.
     *
     * @param memberReference the member (RelatedPerson) FHIR id
     */
    private boolean isFirstNcdMedicalReviewForPatient(String memberReference) {
        if (Objects.isNull(memberReference)) {
            return true;
        }
        // Scoped to the caller's district (UHIS-1885) — same ambient resolution as findExisting().
        // getBatchRequest() would fall back to HAPI's _ALL cross-partition literal under partition mode.
        Bundle countBundle = restApiUtil.getBatchRequestForCurrentUser(String.format(
                Constants.GET_NCD_MEDICAL_REVIEW_ENCOUNTER_COUNT_FOR_PATIENT,
                memberReference, FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE));
        return Objects.isNull(countBundle) || countBundle.getTotal() == Constants.ZERO;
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
        return String.format(Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_MATCH_URL,
                StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, visitId),
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE);
    }

    private Optional<Encounter> findExisting(String visitId) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_NCD_MEDICAL_REVIEW_ENCOUNTER_BY_VISIT,
                StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, visitId),
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE));
        if (!bundle.isEmpty() && !bundle.getEntry().isEmpty()) {
            return Optional.of((Encounter) bundle.getEntry().getFirst().getResource());
        }
        return Optional.empty();
    }
}
