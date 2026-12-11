package com.mdtlabs.coreplatform.fhirmapper.common.utils.respository;

import java.util.List;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;

/**
 * Repository for resolving a {@link User}'s own single FHIR read-partition district from just
 * their DB user id - the same resolution auth-service's {@code AuthenticationSuccess
 * .resolveDistrictCode(User)} applies at login (villages -&gt; district if exactly one, else
 * organizations -&gt; health facility -&gt; district if exactly one), re-expressed to start from a
 * bare id since fhir-mapper never has a preloaded {@link User} entity (see UHIS-1885 for the
 * original login-time logic this mirrors).
 * <p>
 * Extends {@link JpaRepository} following the same fhir-mapper-local-repository-over-a-
 * common-service-entity pattern as {@link HealthFacilityDistrictRepository}.
 * </p>
 */
@Repository
public interface UserDistrictRepository extends JpaRepository<User, Long> {

    /**
     * Telecounselor roles are intentionally excluded from single-district resolution - their
     * access is cross-district by design (see UHIS-1969), matching auth-service's own exclusion.
     */
    @Query("select case when count(r) > 0 then true else false end from User u join u.roles r "
            + "where u.id = :userId and r.name in :telecounselorRoles")
    boolean isTelecounselor(@Param("userId") Long userId, @Param("telecounselorRoles") List<String> telecounselorRoles);

    /**
     * Scalar projection deliberately avoids loading the full {@link User} entity.
     */
    @Query("select distinct d.code from District d where d.id in "
            + "(select v.districtId from User u join u.villages v where u.id = :userId)")
    Set<String> findDistrictCodesByUserVillages(@Param("userId") Long userId);

    /**
     * Facility-scoped roles (e.g. Nurse, CHCP) have no user_village row - fall back to the
     * district of their organization's linked health facility instead, matching auth-service's
     * own fallback.
     */
    @Query("select distinct hf.district.code from HealthFacility hf where hf.id in "
            + "(select o.formDataId from User u join u.organizations o where u.id = :userId)")
    Set<String> findDistrictCodesByUserOrganizations(@Param("userId") Long userId);

    /**
     * True if {@code districtId} is one of the user's assigned districts ({@code user_district}) -
     * the assignment TeleCounsellor roles are scoped by, used to stop a TeleCounsellor from
     * reading another district's FHIR partition by sending an Upazila outside their assignment.
     */
    @Query("select case when count(ud) > 0 then true else false end from UserDistrict ud "
            + "where ud.userId = :userId and ud.districtId = :districtId "
            + "and ud.isActive = true and ud.isDeleted = false")
    boolean isDistrictAssignedToUser(@Param("userId") Long userId, @Param("districtId") Long districtId);

    /**
     * Codes (FHIR partition names) of the user's active {@code user_district} assignments - the only
     * partitions a TeleCounsellor's patient may be resolved to.
     */
    @Query("select distinct d.code from District d where d.id in "
            + "(select ud.districtId from UserDistrict ud where ud.userId = :userId "
            + "and ud.isActive = true and ud.isDeleted = false)")
    Set<String> findAssignedDistrictCodes(@Param("userId") Long userId);
}
