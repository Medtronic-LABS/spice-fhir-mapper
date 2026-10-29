package com.mdtlabs.coreplatform.fhirmapper.membertransfer.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberTransferMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberTransferPageDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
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

    public MemberTransferServiceImpl(RestApiUtil restApiUtil, FhirMapper fhirMapper) {
        this.restApiUtil = restApiUtil;
        this.fhirMapper = fhirMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MemberTransferPageDTO getSkRegisteredMembers(Long unionId, Long villageId, int skip, int limit,
                                                        String gender, Integer minAge, Integer maxAge) {
        if (Objects.isNull(unionId) || Objects.isNull(villageId) || skip < 0 || limit <= 0) {
            throw new BadRequestException(INVALID_INPUT_CODE);
        }
        StringBuilder url = new StringBuilder(String.format(Constants.MEMBER_TRANSFER_SEARCH_PAGE_PARAMS,
                identifier(FhirIdentifierConstants.UNION_SYSTEM_URL, String.valueOf(unionId)),
                identifier(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, String.valueOf(villageId)),
                identifier(FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL,
                        com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_SHASTIYA_KORMI),
                skip, limit));
        appendFilters(url, gender, minAge, maxAge, LocalDate.now());
        Bundle bundle = restApiUtil.getBatchRequest(url.toString());
        List<HouseholdMemberDTO> members = new ArrayList<>();
        long total = 0;
        if (Objects.nonNull(bundle)) {
            total = bundle.getTotal();
            for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
                if (entry.getResource() instanceof RelatedPerson relatedPerson) {
                    members.add(fhirMapper.toHouseholdMember(relatedPerson));
                }
            }
        }
        Map<String, String> headNames = getHouseholdHeadNames(members);
        return new MemberTransferPageDTO(members.stream().map(member -> toCard(member, headNames)).toList(), total);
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
     * One batched query per {@value #HOUSEHOLD_ID_CHUNK_SIZE} households instead of one per member.
     */
    private Map<String, String> getHouseholdHeadNames(List<HouseholdMemberDTO> members) {
        List<String> householdIds = members.stream().map(HouseholdMemberDTO::getHouseholdId)
                .filter(StringUtils::isNotBlank).distinct().toList();
        Map<String, String> headNames = new HashMap<>();
        for (int from = 0; from < householdIds.size(); from += HOUSEHOLD_ID_CHUNK_SIZE) {
            List<String> chunk = householdIds.subList(from, Math.min(from + HOUSEHOLD_ID_CHUNK_SIZE,
                    householdIds.size()));
            String householdIdentifiers = chunk.stream()
                    .map(id -> identifier(FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL, id))
                    .collect(Collectors.joining(Constants.COMMA));
            String url = String.format(Constants.MEMBER_TRANSFER_HOUSEHOLD_HEAD_PARAMS, householdIdentifiers,
                    identifier(FhirIdentifierConstants.IS_HOUSEHOLD_HEAD_SYSTEM_URL, Constants.STRING_TRUE));
            Bundle bundle = restApiUtil.getAllPages(url);
            if (Objects.isNull(bundle)) {
                continue;
            }
            for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
                if (entry.getResource() instanceof RelatedPerson relatedPerson) {
                    HouseholdMemberDTO head = fhirMapper.toHouseholdMember(relatedPerson);
                    if (StringUtils.isNotBlank(head.getHouseholdId())) {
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
