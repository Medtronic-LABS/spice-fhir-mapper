package com.mdtlabs.coreplatform.fhirmapper.common.utils.respository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

/**
 * Resolves a village id (a FHIR union-id or village-id identifier value on a Patient / RelatedPerson)
 * to the id of the district it belongs to. Scalar projection, same fhir-mapper-local-repository-over-a-
 * common-service-entity pattern as {@link ChiefdomDistrictRepository}.
 */
@Repository
public interface VillageDistrictRepository extends JpaRepository<Village, Long> {

    @Query("select v.districtId from Village v where v.id = :villageId and v.isDeleted = false")
    Optional<Long> findDistrictIdByVillageId(@Param("villageId") Long villageId);
}
