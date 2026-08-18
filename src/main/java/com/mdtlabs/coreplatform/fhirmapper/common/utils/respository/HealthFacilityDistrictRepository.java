package com.mdtlabs.coreplatform.fhirmapper.common.utils.respository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

/**
 * Repository interface for resolving a {@link HealthFacility}'s district code.
 * <p>
 * Extends {@link JpaRepository} following the same fhir-mapper-local-repository-over-a-
 * common-service-entity pattern as {@link MetaCodeDetailsRepository}. Used to resolve the HAPI
 * FHIR partition (district code) a facility's writes belong to - see UHIS-1882/UHIS-1883.
 * </p>
 */
@Repository
public interface HealthFacilityDistrictRepository extends JpaRepository<HealthFacility, Long> {

    /**
     * Scalar projection deliberately avoids loading the full {@link HealthFacility} entity, which
     * carries eager, cascading collections (clinical/customized workflows) unrelated to this lookup.
     */
    @Query("select hf.district.code from HealthFacility hf where hf.fhirId = :fhirId and hf.isDeleted = false")
    Optional<String> findDistrictCodeByFhirId(@Param("fhirId") String fhirId);
}
