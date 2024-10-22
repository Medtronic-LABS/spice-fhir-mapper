package com.mdtlabs.coreplatform.fhirmapper.registration.service.impl;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientValidationResponseDTO;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.VitalSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.converter.PregnancyConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Coverage;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Patient.PatientLinkComponent;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.Address.AddressUse;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO.DataDTO;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.registration.service.RegistrationService;

/**
 * <p>
 * This class is a service class to perform operation on Resgistration.
 * </p>
 *
 * @author Karthick M created on Aug 05, 2024
 */
@Service
public class RegistrationServiceImpl implements RegistrationService {

    private final RestApiUtil restApiUtil;
    private final FhirUtils fhirUtils;
    private final CommonConverter commonConverter;
    private final PregnancyConverter pregnancyConverter;
    private final VitalSignsConverter vitalSignsConverter;

    private final String GET_MEMBER_BY_IDENTITY_VALUE = "RelatedPerson?identifier=%s|%s";
    private final String GET_PATIENT_BY_IDENTITY_VALUE = "Patient?identifier=%s|%s";
    private final String GET_PATIENT_BY_ID = "Patient?_id=%s";
    private final String GET_MEMBER_BY_ID = "RelatedPerson?_id=%s";
    private final String GET_MEMBER_BY_IDENTITY_TYPE_AND_VALUE = "RelatedPerson?identifier=%s|%s";


    public RegistrationServiceImpl(RestApiUtil restApiUtil, FhirUtils fhirUtils,
                                   CommonConverter commonConverter, PregnancyConverter pregnancyConverter,
                                   VitalSignsConverter vitalSignsConverter) {
        this.restApiUtil = restApiUtil;
        this.fhirUtils = fhirUtils;
        this.commonConverter = commonConverter;
        this.pregnancyConverter = pregnancyConverter;
        this.vitalSignsConverter = vitalSignsConverter;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public EnrollmentResponseDTO registerPatientAndMember(EnrollmentRequestDTO request) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        RelatedPerson member = createMember(request, bundle);
        Patient patient = createPatient(request, member,bundle);
        linkPatientToRelatedPerson(member, request);
        if (Objects.nonNull(request.getBioMetrics()) && Objects.nonNull(request.getBioMetrics().getIsPregnant())) {
            PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
            pregnancyDetailsDTO.setIsPregnant(request.getBioMetrics().getIsPregnant());
            pregnancyDetailsDTO.setProvenance(request.getProvenance());
            Observation pregnancyObservation = pregnancyConverter.createPregnancyObservation(
                    pregnancyDetailsDTO);
            pregnancyObservation.addPerformer(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                    request.getProvenance().getOrganizationId())));
            pregnancyObservation.addPerformer(new Reference(StringUtil.concatString(
                    String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, request.getMemberId())));
            pregnancyObservation.setSubject(new Reference(request.getPatientId()));
            commonConverter.setObservationDetailsInBundle(bundle, pregnancyObservation,
                    FhirConstants.PREGNANCY_IDENTIFIER_URL, request.getProvenance());
            Observation vitalSignsObservation = createVitalSignsObservation(bundle, request,
                    pregnancyDetailsDTO.getProvenance());
            setObservationDetails(bundle, vitalSignsObservation, request, FhirConstants.VITAL_SIGNS_IDENTIFIER_URL,
                    pregnancyDetailsDTO.getProvenance());
        }
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(
                fhirUtils.getFhirBaseUrl(), restApiUtil.constructRequestEntity(bundle));
        return constructResponse(patient, request);
    }

    /**
     * Process and create FHIR vital signs observation based on given
     * bundle details
     *
     * @param bundle        The FHIR bundle entity it contains patient vital observations.
     * @param request       EnrollmentRequestDTO instance.
     * @param provenanceDTO The ProvenanceDTO entity to store performers information
     * @return Converted FHIR Observation entity.
     */
    private Observation createVitalSignsObservation(Bundle bundle, EnrollmentRequestDTO request,
                                                    ProvenanceDTO provenanceDTO) {
        VitalSignsDTO vitalSignsDTO = new VitalSignsDTO();
        vitalSignsDTO.setRelatedPersonId(request.getMemberId());
        vitalSignsDTO.setProvenanceDTO(provenanceDTO);
        vitalSignsDTO.setPregnancyObservation(commonConverter.getObservationFromBundleByIdentifier(
                bundle, FhirConstants.PREGNANCY_IDENTIFIER_URL));
        Observation observation = vitalSignsConverter.createOrUpdateVitalSigns(vitalSignsDTO, bundle);
        commonConverter.setObservationText(observation, FhirConstants.VITAL_SIGNS);
        return observation;
    }

    /**
     * Set observation details in FHIR bundle resource
     *
     * @param bundle        The FHIR bundle resource
     * @param observation   The FHIR Observation entity
     * @param identifierUrl The Observation identifier url
     */
    private void setObservationDetails(Bundle bundle, Observation observation, EnrollmentRequestDTO request,
                                       String identifierUrl, ProvenanceDTO provenanceDTO) {
        if (Objects.nonNull(observation)) {
            commonConverter.setObservationDetailsInBundle(bundle, observation, identifierUrl, provenanceDTO);
            observation.addPerformer(new Reference(StringUtil.concatString(String.valueOf(
                    ResourceType.RelatedPerson), Constants.FORWARD_SLASH, request.getMemberId())));
            observation.setSubject(new Reference(request.getPatientId()));
            observation.addPerformer(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                    provenanceDTO.getOrganizationId())));
        }
    }

    /**
     * Links a patient to a related person
     *
     * @param relatedPerson
     * @param request
     */
    private void linkPatientToRelatedPerson(RelatedPerson relatedPerson, EnrollmentRequestDTO request) {
        relatedPerson.setPatient(new Reference(request.getPatientId()));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PatientValidationResponseDTO isPatientPresentInRelatedPerson(BioDataDTO request) {
        String url =String.format(GET_MEMBER_BY_IDENTITY_TYPE_AND_VALUE, FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, request.getIdentityValue());
        Bundle bundle = restApiUtil.getBatchRequest(url);
        if (!bundle.getEntry().isEmpty()) {
            RelatedPerson relatedPerson = (RelatedPerson) bundle.getEntry().getFirst().getResource();
            if(relatedPerson.getIdentifier().stream().anyMatch(id -> Objects.equals(id.getValue(), Constants.ENROLLED))) {
                throw new Validation(4000);
            }
        }
        return null;
    }

    /**
     * Create a patient resource and updated is patient is present.
     * 
     * @param request
     * @param transcationBundle
     * @return Patient resource
     */
    private Patient createPatient(EnrollmentRequestDTO request, RelatedPerson member, Bundle transcationBundle) {
        Bundle bundle = null;
        if (Objects.isNull(request.getPatientId())) {
            bundle = restApiUtil.getBatchRequest(String.format(GET_PATIENT_BY_IDENTITY_VALUE, FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, request.getBioData().getIdentityValue()));
        } else {
            bundle = restApiUtil.getBatchRequest(String.format(GET_PATIENT_BY_ID, request.getPatientId()));
        }

        if (!Objects.isNull(bundle) && !bundle.getEntry().isEmpty()) {
            Patient patient = (Patient) bundle.getEntry().getFirst().getResource();
            if(patient.getIdentifier().stream().anyMatch(id -> Objects.equals(id.getValue(), Constants.ENROLLED))) {
                throw new Validation(4000);
            }
            mapPatient(patient, request);
            createCoverage(request , patient.getIdPart(), transcationBundle);
            fhirUtils.setBundle(StringUtil.concatString(ResourceType.Patient.toString(), Constants.FORWARD_SLASH,
                            patient.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, patient.getIdPart()),
                        Bundle.HTTPVerb.PUT, patient, transcationBundle, request.getProvenance());
            member.setIdentifier(patient.getIdentifier());
            request.setPatientId(String.format(FhirConstants.PATIENT_ID, patient.getIdPart()));
            return patient;
        } else{
            Patient patient = new Patient();
            String uuid =  fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
            mapPatient(patient, request);
            createCoverage(request, fullUrl, transcationBundle);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, patient, transcationBundle, request.getProvenance());
            request.setPatientId(url);
            return patient;
        }
    }

    /**
     * Maps requests values to patient resource.
     * 
     * @param patient 
     * @param request
     */
    private void mapPatient(Patient patient, EnrollmentRequestDTO request) {
        updateIdentifiers(patient.getIdentifier(), request);
        patient.setName(List.of(commonConverter.createHumanName(request.getBioData().getFirstName(),
                request.getBioData().getMiddleName(), request.getBioData().getLastName())));

        patient.setAddress(new ArrayList<>());
		patient.addAddress(commonConverter.createAddress(request.getBioData().getCountry(), request.getBioData().getDistrict(), 
            request.getBioData().getChiefdom(), request.getBioData().getVillage()));

        patient.addAddress(new Address().setUse(AddressUse.TEMP).setText(request.getBioData().getLandmark()));
        
        patient.setGender(Enumerations.AdministrativeGender.fromCode(request.getBioMetrics().getGender()));
        patient.setActive(true);
        patient.setBirthDate(request.getBioMetrics().getDateOfBirth());  //
        patient.setTelecom(List.of(createContactPoint(request.getBioData().getPhoneNumber(), request.getBioData().getPhoneNumberCategory())));

        Extension educationextension = new Extension();
        educationextension.setUrl("http://hl7.org/fhir/StructureDefinition/patientEducationLevel");
        educationextension.setValue(new CodeableConcept().setText(request.getBioData().getLevelOfEducation()));

        Extension enrollmentAtExtension = new Extension();
        enrollmentAtExtension.setUrl("http://hl7.org/fhir/StructurecreateCoverageDefinition/enrollmentAt");
        enrollmentAtExtension.setValue(new DateTimeType(request.getDateOfEnrollment()));

        patient.addExtension(educationextension).addExtension(enrollmentAtExtension);
        if (!StringUtils.isEmpty(request.getQrCode())) {
            patient.addPhoto(commonConverter.createAttachment(request.getQrCode()));
        }
        patient.setLink(List.of(new PatientLinkComponent().setOther(new Reference(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, request.getMemberId())))));
        patient.setManagingOrganization(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization), Constants.FORWARD_SLASH, request.getHealthFacilityFhirId())));
    }

    /**
     * Create a Member resource or updating Member if it already present.
     * 
     * @param request
     * @param transcationBundle
     * @return RelatedPerson resource
     */
    private RelatedPerson createMember(EnrollmentRequestDTO request, Bundle transcationBundle) {
        Bundle bundle = null;
        if (Objects.isNull(request.getId())) {
            bundle = restApiUtil.getBatchRequest(String.format(GET_MEMBER_BY_IDENTITY_VALUE, FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, request.getBioData().getIdentityValue()));
        } else {
            bundle = restApiUtil.getBatchRequest(String.format(GET_MEMBER_BY_ID, request.getId()));
        }
        if (!Objects.isNull(bundle) && !bundle.getEntry().isEmpty()) {
            RelatedPerson member = (RelatedPerson) bundle.getEntry().getFirst().getResource();
            mapRelatedPerson(member, request);
            fhirUtils.setBundle(StringUtil.concatString(ResourceType.RelatedPerson.toString(), Constants.FORWARD_SLASH, member.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, member.getIdPart()),
                        Bundle.HTTPVerb.PUT, member, transcationBundle, request.getProvenance());
            request.setMemberId(member.getIdPart());
            
            return member;
        } else {
            RelatedPerson member = new RelatedPerson();
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, fullUrl);
            mapRelatedPerson(member, request);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, member, transcationBundle, request.getProvenance());
            request.setMemberId(fullUrl);
            return member;
        }
    } 
    
    /**
     * Maps requests values to RelatedPerson resource.
     * 
     * @param patient 
     * @param request 
     */
    private void mapRelatedPerson(RelatedPerson relatedPerson, EnrollmentRequestDTO request) {
        updateIdentifiers(relatedPerson.getIdentifier(), request);
            
        relatedPerson.setName(List.of(commonConverter.createHumanName(request.getBioData().getFirstName(), request.getBioData().getMiddleName(), request.getBioData().getLastName())));
        relatedPerson.setGender(Enumerations.AdministrativeGender.fromCode(request.getBioMetrics().getGender()));
        relatedPerson.setActive(true);
        relatedPerson.setBirthDate(request.getBioMetrics().getDateOfBirth());  // if age given data should be calculated.
        relatedPerson.setTelecom(new ArrayList<>());
        relatedPerson.addTelecom(createContactPoint(request.getBioData().getPhoneNumber(), request.getBioData().getPhoneNumberCategory()));

        relatedPerson.setAddress(List.of(createAddress(request.getBioData().getCountry(), request.getBioData().getDistrict(), 
                    request.getBioData().getChiefdom(), request.getBioData().getVillage())));
    }

    /**
     * Creates Coverage resource and maps the values form request.
     * 
     * @param request
     * @param patientReference
     * @param bundle
     */
    private void createCoverage(EnrollmentRequestDTO request, String patientReference, Bundle bundle) {
        if (!Objects.isNull(request.getBioData().getInsuranceStatus()) && Boolean.TRUE.equals(request.getBioData().getInsuranceStatus())) {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(String.valueOf(ResourceType.Coverage), Constants.FORWARD_SLASH, fullUrl);
            Coverage coverage = new Coverage();
            coverage.setStatus(Coverage.CoverageStatus.ACTIVE);
            coverage.setSubscriberId(request.getBioData().getInsuranceId());
            coverage.setType(request.getBioData().getInsuranceType().equalsIgnoreCase(MetaCodeConstants.OTHER) ? 
                fhirUtils.createCodeableConcept(MetaCodeConstants.OTHER + Constants.HIGHFIN + request.getBioData().getOtherInsurance()) : 
                fhirUtils.createCodeableConcept(request.getBioData().getInsuranceType()));
            coverage.setBeneficiary(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, patientReference)));
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, coverage, bundle, request.getProvenance());
        }
    }

    /**
     * Creates Contact point where patients telecom details added.
     * 
     * @param phoneNumber
     * @param phoneNumberCategory
     * @return ContactPoint
     */
    private ContactPoint createContactPoint(String phoneNumber, String phoneNumberCategory) {
        ContactPoint contactPoint = new ContactPoint();
        contactPoint.setSystem(ContactPoint.ContactPointSystem.PHONE);
        contactPoint.setValue(phoneNumber);
        contactPoint.setUse(commonConverter.getFhirPhoneNumberCategory(phoneNumberCategory.toLowerCase()));
        return contactPoint;
    }


    /**
     * Creates Address where patients address details added.
     * 
     * @param country
     * @param district
     * @param chiefdom
     * @param village
     * @return
     */
    private Address createAddress(DataDTO country, DataDTO district, DataDTO chiefdom, DataDTO village) {
        Address address = new Address();
        address.setCountry(country.getName());
		address.setDistrict(district.getName());
		address.setCity(chiefdom.getName());
        address.setText(village.getName());
        return address;
    }

    /**
     * Constructs response from registration.
     * 
     * @param patient
     * @param request
     * @return EnrollmentResponseDTO.
     */
    private EnrollmentResponseDTO constructResponse(Patient patient, EnrollmentRequestDTO request) {
        EnrollmentResponseDTO response = new EnrollmentResponseDTO();
        response.setDateOfEnrollment(request.getDateOfEnrollment());
        response.setAge(request.getBioMetrics().getAge());
        response.setName(patient.getName().getFirst().getText());
        response.setNationalId(request.getBioData().getIdentityValue());
        response.setProgramId(request.getVirtualId());
        response.setPhoneNumber(request.getBioData().getPhoneNumber());
        response.setGender(request.getBioMetrics().getGender());
        return response;
    }

    /**
     * Adds identifies for patient.
     * 
     * @param identifiers
     * @param request
     */
    private void updateIdentifiers(List<Identifier> identifiers, EnrollmentRequestDTO request) {
        Map<String, Identifier> identifierMap = new HashMap<>();
        identifiers.forEach(identifier -> identifierMap.put(identifier.getSystem(), identifier));
        if (!StringUtils.isEmpty(request.getBioData().getIdentityType())) {
            if (identifierMap.containsKey(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL)) {
                identifierMap.get(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL).setValue(request.getBioData().getIdentityType());
            } else {
                identifiers.add((new Identifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL)
                    .setValue(request.getBioData().getIdentityType())));
            }
        }
        if (!StringUtils.isEmpty(request.getBioData().getIdentityValue())) {
            if (identifierMap.containsKey(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID)) {
                identifierMap.get(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID).setValue(request.getBioData().getIdentityValue());
            } else {
                identifiers.add((new Identifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID)
                    .setValue(request.getBioData().getIdentityValue())));
            }
        }
        if (!Objects.isNull(request.getBioData().getVillage()) && !Objects.isNull(request.getBioData().getVillage().getId())) {

            if (identifierMap.containsKey(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)) {
                identifierMap.get(FhirIdentifierConstants.VILLAGE_SYSTEM_URL).setValue(request.getBioData().getVillage().getId().toString());
            } else {
                identifiers.add((new Identifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                    .setValue(request.getBioData().getVillage().getId().toString())));
            }
        }
        if (!StringUtils.isEmpty(request.getVirtualId())) {
            if (identifierMap.containsKey(FhirIdentifierConstants.VIRTUAL_ID_SYSTEM_URL)) {
                identifierMap.get(FhirIdentifierConstants.VIRTUAL_ID_SYSTEM_URL).setValue(request.getVirtualId());
            } else {
                identifiers.add(new Identifier().setSystem(FhirIdentifierConstants.VIRTUAL_ID_SYSTEM_URL)
                    .setValue(request.getVirtualId()));
            }
        }
        if (identifierMap.containsKey(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)) {
            identifierMap.get(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL).setValue(Constants.ENROLLED);
        } else {
            identifiers.add(new Identifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(Constants.ENROLLED));
        }
        if (Objects.nonNull(request.getBioData())
                && Objects.nonNull(request.getBioData().getCountry())
                && Objects.nonNull(request.getBioData().getCountry().getId())) {
            if (identifierMap.containsKey(FhirIdentifierConstants.COUNTRY_ID_SYSTEM_URL)) {
                identifierMap.get(FhirIdentifierConstants.COUNTRY_ID_SYSTEM_URL).setValue(
                        request.getBioData().getCountry().getId().toString());
            } else {
                identifiers.add(new Identifier().setSystem(FhirIdentifierConstants.COUNTRY_ID_SYSTEM_URL)
                        .setValue(request.getBioData().getCountry().getId().toString()));
            }
        }
        if (Objects.nonNull(request.getHealthFacilityFhirId())) {
            if (identifierMap.containsKey(FhirIdentifierConstants.ORGANIZATION_ID_SYSTEM_URL)) {
                identifierMap.get(FhirIdentifierConstants.ORGANIZATION_ID_SYSTEM_URL).setValue(
                        request.getHealthFacilityFhirId());
            } else {
                identifiers.add(new Identifier().setSystem(FhirIdentifierConstants.ORGANIZATION_ID_SYSTEM_URL)
                        .setValue(request.getHealthFacilityFhirId()));
            }
        }
    }
}
