package com.mdtlabs.coreplatform.fhirmapper.common.utils.respository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;

/**
 * Resolves an Upazila ({@link Chiefdom}) to the id of the district it belongs to, so a
 * TeleCounsellor request scoped to one Upazila can be routed to that district's FHIR partition.
 * Scalar projection, same fhir-mapper-local-repository-over-a-common-service-entity pattern as
 * {@link DistrictCodeRepository}.
 */
@Repository
public interface ChiefdomDistrictRepository extends JpaRepository<Chiefdom, Long> {

    @Query("select c.districtId from Chiefdom c where c.id = :upazilaId and c.isDeleted = false")
    Optional<Long> findDistrictIdByUpazilaId(@Param("upazilaId") Long upazilaId);
}
