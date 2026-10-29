package com.mdtlabs.coreplatform.fhirmapper.common.utils.respository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;

/**
 * Resolves a {@link District}'s code (the HAPI FHIR partition name) from its id, for reads that already know the
 * district (e.g. Member Transfer search).
 */
@Repository
public interface DistrictCodeRepository extends JpaRepository<District, Long> {

    @Query("select d.code from District d where d.id = :districtId and d.isDeleted = false")
    Optional<String> findCodeById(@Param("districtId") Long districtId);
}
