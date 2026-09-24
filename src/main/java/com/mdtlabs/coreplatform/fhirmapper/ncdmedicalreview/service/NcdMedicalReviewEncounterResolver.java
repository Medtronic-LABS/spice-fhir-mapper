package com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service;

import java.util.Optional;

import org.hl7.fhir.r4.model.Encounter;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;

/**
 * <p>
 * Resolves the single {@code ncdmedicalreview} Encounter shared by every
 * artifact (BP log, glucose log, lab test, prescription, finalize) created
 * during one NCD medical-review visit, so those artifacts attach to one
 * Encounter instead of each creating their own.
 * </p>
 */
public interface NcdMedicalReviewEncounterResolver {

    /**
     * Finds the existing {@code ncdmedicalreview} Encounter under the given
     * visit, if one already exists. Otherwise builds (but does not persist) a
     * new one with {@code partOf} set to the visit. Callers are responsible for
     * adding the returned Encounter to their own transaction bundle when
     * {@link ResolvedEncounter#isNew()} is {@code true}.
     *
     * <p>Every caller must pass {@code shasthyaShebikaId} explicitly (even as {@code null}) rather
     * than relying on an overload default: this Encounter can be first created by the Assessment
     * (BP/glucose), Investigation, Prescription or NcdMedicalReview call for a visit, whichever
     * happens to run first, and the SS it's tagged with is immutable transaction data — set only
     * on that first creation, never retagged on reuse (UHIS-2556). Silently omitting it from any
     * one caller reproduces the SS attribution gap UHIS-2533 exists to fix.</p>
     *
     * @param visitId           the {@code medicalreviewvisit} Encounter id this review belongs to
     * @param patientReference  the FHIR Patient reference
     * @param memberReference   the FHIR RelatedPerson reference
     * @param villageId         the village identifier, may be {@code null}
     * @param shasthyaShebikaId the SS (Shasthya Shebika) id tagged for this assessment, may be {@code null}
     * @param provenance        provenance to stamp onto a newly built Encounter; when an existing
     *                          Encounter is found, a strictly later {@code modifiedDate} advances
     *                          {@code period.start}/{@code period.end} (Last Visit Date) and sets
     *                          {@link ResolvedEncounter#needsUpdate()}
     * @return the resolved Encounter and whether it still needs to be persisted
     */
    ResolvedEncounter resolveOrBuild(String visitId, String patientReference, String memberReference,
                                     String villageId, String shasthyaShebikaId, ProvenanceDTO provenance);

    /**
     * Read-only lookup: finds the existing {@code ncdmedicalreview} Encounter id under the given
     * visit, if one has ever been recorded. Used by history/details reads that key off the visit id
     * but need to find records that were attached to the shared review Encounter, not the visit itself.
     *
     * @param visitId the {@code medicalreviewvisit} Encounter id
     * @return the shared Encounter's id, or empty if none exists yet for this visit
     */
    Optional<String> findExistingEncounterId(String visitId);

    /**
     * Builds the FHIR conditional-create match-url (the same criteria {@link #resolveOrBuild}'s
     * existence check searches on) for the given visit. Callers must set this as
     * {@code Bundle.entry.request.ifNoneExist} on the POST entry when adding a newly built
     * Encounter (from {@link ResolvedEncounter#isNew()}) to their bundle, so that two concurrent
     * requests for the same visit converge on one Encounter server-side instead of racing.
     *
     * @param visitId the {@code medicalreviewvisit} Encounter id this review belongs to
     * @return the conditional-create match-url (without the leading {@code Encounter?})
     */
    String getConditionalCreateMatchUrl(String visitId);

    /**
     * Result of {@link #resolveOrBuild}.
     *
     * @param encounter   the existing (persisted) or newly built (unpersisted) Encounter
     * @param isNew       {@code true} when {@code encounter} still needs to be added to a bundle and POSTed
     * @param needsUpdate {@code true} when an existing Encounter was mutated (e.g. period.start advanced
     *                    to a newer visit date) and must be PUT back
     */
    record ResolvedEncounter(Encounter encounter, boolean isNew, boolean needsUpdate) {

        public ResolvedEncounter(Encounter encounter, boolean isNew) {
            this(encounter, isNew, false);
        }

        /** {@code true} when the Encounter must be written (POST if new, PUT if updated). */
        public boolean needsPersisting() {
            return isNew || needsUpdate;
        }
    }
}
