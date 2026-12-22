package com.mdtlabs.coreplatform.fhirmapper.membertransfer.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberTransferMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberTransferPageDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.DistrictPartitionResolver;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.membertransfer.service.MemberTransferQuery;
import com.mdtlabs.coreplatform.fhirmapper.membertransfer.service.MemberTransferService;

/**
 * {@inheritDoc}
 */
@Service
public class MemberTransferServiceImpl implements MemberTransferService {

    private static final int HOUSEHOLD_ID_CHUNK_SIZE = 50;
    private static final int INVALID_INPUT_CODE = 1018;

    private final RestApiUtil restApiUtil;
    private final FhirMapper fhirMapper;
    private final DistrictPartitionResolver districtPartitionResolver;

    public MemberTransferServiceImpl(RestApiUtil restApiUtil, FhirMapper fhirMapper,
                                     DistrictPartitionResolver districtPartitionResolver) {
        this.restApiUtil = restApiUtil;
        this.fhirMapper = fhirMapper;
        this.districtPartitionResolver = districtPartitionResolver;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MemberTransferPageDTO getSkRegisteredMembers(MemberTransferQuery query) {
        if (Objects.isNull(query) || Objects.isNull(query.unionId()) || Objects.isNull(query.villageId())
                || query.skip() < 0 || query.limit() <= 0) {
            throw new BadRequestException(INVALID_INPUT_CODE);
        }
        String districtCode = districtPartitionResolver.resolveDistrictCodeByDistrictId(query.districtId());
        if (StringUtils.isBlank(districtCode)) {
            Logger.logWarn("No FHIR partition code for districtId=" + query.districtId()
                    + "; member transfer search falls back to all partitions");
        }
        MemberTransferQuery.Filters filters = filtersOf(query);
        String searchText = StringUtils.trimToNull(filters.search());
        String digits = Objects.nonNull(searchText) ? toDigitsIfNumeric(searchText) : null;
        List<RelatedPerson> persons = new ArrayList<>();
        long total = 0;
        if (Objects.nonNull(digits)) {
            // FHIR cannot OR NID and phone in one query: run both exact queries and merge.
            Map<String, RelatedPerson> merged = new LinkedHashMap<>();
            for (String extra : numericSearchParams(digits)) {
                Bundle bundle = restApiUtil.getBatchRequest(
                        buildUrl(query, 0, query.skip() + query.limit(), extra), districtCode);
                collect(bundle, merged);
            }
            List<RelatedPerson> sorted = new ArrayList<>(merged.values());
            sorted.sort(Comparator.comparing((RelatedPerson rp) -> rp.getMeta().getLastUpdated(),
                    Comparator.nullsLast(Comparator.reverseOrder())));
            total = sorted.size();
            persons = sorted.subList(Math.min(query.skip(), sorted.size()),
                    Math.min(query.skip() + query.limit(), sorted.size()));
        } else {
            String extra = Objects.nonNull(searchText) ? String.format(Constants.MEMBER_TRANSFER_NAME_PARAM,
                    searchText.replaceAll("[&=#%|,+]", "").trim()) : "";
            Bundle bundle = restApiUtil.getBatchRequest(
                    buildUrl(query, query.skip(), query.limit(), extra), districtCode);
            if (Objects.nonNull(bundle)) {
                total = bundle.getTotal();
                Map<String, RelatedPerson> page = new LinkedHashMap<>();
                collect(bundle, page);
                persons = new ArrayList<>(page.values());
            }
        }
        List<HouseholdMemberDTO> members = persons.stream().map(fhirMapper::toHouseholdMember).toList();
        Map<String, String> headNames = getHouseholdHeadNames(members, districtCode);
        return new MemberTransferPageDTO(members.stream().map(member -> toCard(member, headNames)).toList(), total);
    }

    private static MemberTransferQuery.Filters filtersOf(MemberTransferQuery query) {
        return Objects.nonNull(query.filters()) ? query.filters()
                : new MemberTransferQuery.Filters(null, null, null, null);
    }

    private String buildUrl(MemberTransferQuery query, int skip, int limit, String extraParams) {
        StringBuilder url = new StringBuilder(String.format(Constants.MEMBER_TRANSFER_SEARCH_PAGE_PARAMS,
                identifier(FhirIdentifierConstants.UNION_SYSTEM_URL, String.valueOf(query.unionId())),
                identifier(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, String.valueOf(query.villageId())),
                identifier(FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL,
                        com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_SHASTIYA_KORMI),
                skip, limit));
        MemberTransferQuery.Filters filters = filtersOf(query);
        appendFilters(url, filters.gender(), filters.minAge(), filters.maxAge(), LocalDate.now());
        return url.append(extraParams).toString();
    }

    private static void collect(Bundle bundle, Map<String, RelatedPerson> into) {
        if (Objects.isNull(bundle)) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (entry.getResource() instanceof RelatedPerson relatedPerson) {
                String id = relatedPerson.getIdElement().getIdPart();
                into.putIfAbsent(StringUtils.isNotBlank(id) ? id : "anon-" + into.size(), relatedPerson);
            }
        }
    }

    /**
     * Digits-only search text (spaces, dashes and a leading plus ignored), else null so it is treated as a name.
     */
    public static String toDigitsIfNumeric(String text) {
        String stripped = text.replaceAll("[\\s-]", "");
        if (stripped.startsWith("+")) {
            stripped = stripped.substring(1);
        }
        return !stripped.isEmpty() && stripped.chars().allMatch(Character::isDigit) ? stripped : null;
    }

    /**
     * The two exact-match query fragments for a numeric search: NID identifier, and phone (telecom) in the stored
     * formats {@code 01712..} and {@code 8801712..}.
     */
    public static List<String> numericSearchParams(String digits) {
        Set<String> phones = new LinkedHashSet<>();
        phones.add(digits);
        String local = null;
        if (digits.startsWith("880")) {
            local = Constants.ZERO_STRING + digits.substring(3);
        } else if (digits.startsWith(Constants.ZERO_STRING)) {
            local = digits;
        }
        if (Objects.nonNull(local) && local.length() > 1) {
            phones.add(local);
            phones.add("880" + local.substring(1));
        }
        return List.of(
                String.format(Constants.MEMBER_TRANSFER_IDENTIFIER_PARAM,
                        identifier(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, digits)),
                String.format(Constants.MEMBER_TRANSFER_TELECOM_PARAM, String.join(Constants.COMMA, phones)));
    }

    /**
     * Gender maps to FHIR {@code gender}; ages map to {@code birthdate} bounds. A member aged at most
     * {@code maxAge} was born after {@code today - (maxAge + 1)} years; one aged at least {@code minAge} was born
     * on or before {@code today - minAge} years.
     */
    public static void appendFilters(StringBuilder url, String gender, Integer minAge, Integer maxAge, LocalDate today) {
        if (StringUtils.isNotBlank(gender)) {
            url.append(String.format(Constants.MEMBER_TRANSFER_GENDER_PARAM, gender.trim().toLowerCase()));
        }
        if (Objects.nonNull(minAge)) {
            url.append(String.format(Constants.MEMBER_TRANSFER_BIRTHDATE_PARAM, "le", today.minusYears(minAge)));
        }
        if (Objects.nonNull(maxAge)) {
            url.append(String.format(Constants.MEMBER_TRANSFER_BIRTHDATE_PARAM, "gt",
                    today.minusYears(maxAge + 1L)));
        }
    }

    private MemberTransferMemberDTO toCard(HouseholdMemberDTO member, Map<String, String> headNames) {
        MemberTransferMemberDTO card = new MemberTransferMemberDTO();
        card.setMemberId(member.getId());
        card.setPatientId(member.getPatientId());
        card.setMemberName(member.getName());
        card.setGender(member.getGender());
        card.setDateOfBirth(member.getDateOfBirth());
        card.setHouseholdId(member.getHouseholdId());
        card.setExternalMember(StringUtils.isBlank(member.getHouseholdId()));
        card.setHouseholdHeadName(card.isExternalMember() ? null : headNames.get(member.getHouseholdId()));
        card.setPhoneNumber(member.getPhoneNumber());
        card.setNationalId(member.getNationalId());
        card.setUnionId(member.getVillageId());
        card.setVillageId(member.getSubVillageId());
        card.setShasthyaShebikaId(member.getShasthyaShebikaId());
        card.setShasthyaKormiId(Objects.nonNull(member.getShasthyaKormiId()) ? member.getShasthyaKormiId()
                : member.getCreatedBySpiceUserId());
        return card;
    }

    /**
     * One batched query per {@value #HOUSEHOLD_ID_CHUNK_SIZE} households instead of one per member. The head is
     * picked here rather than in the query: the head flag is moving to an extension (UHIS-2964), which FHIR
     * cannot search.
     */
    private Map<String, String> getHouseholdHeadNames(List<HouseholdMemberDTO> members, String districtCode) {
        List<String> householdIds = members.stream().map(HouseholdMemberDTO::getHouseholdId)
                .filter(StringUtils::isNotBlank).distinct().toList();
        Map<String, String> headNames = new HashMap<>();
        for (int from = 0; from < householdIds.size(); from += HOUSEHOLD_ID_CHUNK_SIZE) {
            List<String> chunk = householdIds.subList(from, Math.min(from + HOUSEHOLD_ID_CHUNK_SIZE,
                    householdIds.size()));
            String householdIdentifiers = chunk.stream()
                    .map(id -> identifier(FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL, id))
                    .collect(Collectors.joining(Constants.COMMA));
            String url = String.format(Constants.MEMBER_TRANSFER_HOUSEHOLD_HEAD_PARAMS, householdIdentifiers);
            Bundle bundle = restApiUtil.getAllPages(url, districtCode);
            if (Objects.isNull(bundle)) {
                continue;
            }
            for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
                if (entry.getResource() instanceof RelatedPerson relatedPerson) {
                    HouseholdMemberDTO head = fhirMapper.toHouseholdMember(relatedPerson);
                    if (Boolean.TRUE.equals(head.getIsHouseholdHead()) && StringUtils.isNotBlank(head.getHouseholdId())) {
                        headNames.putIfAbsent(head.getHouseholdId(), head.getName());
                    }
                }
            }
        }
        return headNames;
    }

    private static String identifier(String system, String value) {
        return StringUtil.concatString(system, Constants.VERTICAL_BAR, value);
    }
}
