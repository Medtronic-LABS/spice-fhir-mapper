package com.mdtlabs.coreplatform.fhirmapper.registration.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import javax.xml.bind.DatatypeConverter;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Attachment;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Coverage;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Patient.PatientLinkComponent;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.StringType;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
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


    private final String GET_MEMBER_BY_IDENTITY_VALUE = "RelatedPerson?identifier=%s|%s&identifier=%s|%s";
    private final String GET_PATIENT_BY_IDENTITY_VALUE = "Patient?identifier=%s|%s&identifier=%s|%s";


    public RegistrationServiceImpl(RestApiUtil restApiUtil,
                                    FhirUtils fhirUtils, CommonConverter commonConverter) {
        this.restApiUtil = restApiUtil;
        this.fhirUtils = fhirUtils;
        this.commonConverter = commonConverter;
    }

    /**
     * {@inheritDoc}
     */
    public EnrollmentResponseDTO registerPatientAndMember(EnrollmentRequestDTO request) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        RelatedPerson member = createMember(request, bundle);
        Patient patient = createPatient(request, bundle);
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirUtils.getFhirBaseUrl(), restApiUtil.constructRequestEntity(bundle));  
        return constructResponse(patient, request);
    }

    /**
     * Create a patient resource and updated is patient is present.
     * 
     * @param request
     * @param transcationBundle
     * @return Patient resource
     */
    private Patient createPatient(EnrollmentRequestDTO request, Bundle transcationBundle) {
        Bundle bundle = restApiUtil.getBatchRequest(String.format(GET_PATIENT_BY_IDENTITY_VALUE, FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL, request.getBioData().getIdentityType(), 
                FhirIdentifierConstants.IDENTITY_VALUE_SYSTEM_URL, request.getBioData().getIdentityValue())); // replace empty string with identifer system URL

        if (!bundle.getEntry().isEmpty()) {
            Patient patient = (Patient) bundle.getEntry().getFirst().getResource();
            if(patient.getIdentifier().stream().anyMatch(id -> Objects.equals(id.getValue(), Constants.ENROLLED))) {
                throw new Validation(4000);
            }
            mapPatient(patient, request);
            createCoverage(request ,StringUtil.concatString(ResourceType.RelatedPerson.toString(), Constants.FORWARD_SLASH, patient.getIdPart()), bundle);
            fhirUtils.setBundle(StringUtil.concatString(ResourceType.RelatedPerson.toString(), Constants.FORWARD_SLASH, patient.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, patient.getIdPart()),
                        Bundle.HTTPVerb.PUT, patient, bundle, request.getProvenance());
            return patient;
        } else{
            Patient patient = new Patient();
            String uuid =  fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
            mapPatient(patient, request);
            createCoverage(request, fullUrl, bundle);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, patient, transcationBundle, request.getProvenance());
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
        addIdentifiersToPatient(patient, request);
        patient.setName(List.of(createHumanName(request.getBioData().getFirstName(), request.getBioData().getMiddleName(), request.getBioData().getLastName())));
		patient.addAddress(createAddress(request.getBioData().getCountry(), request.getBioData().getDistrict(), 
            request.getBioData().getChiefdom(), request.getBioData().getVillage()));
        
        patient.setGender(Enumerations.AdministrativeGender.fromCode(request.getBioMetrics().getGender()));
        patient.setActive(true);
        patient.setBirthDate(request.getBioMetrics().getDateOfBirth());  //
        patient.addTelecom(createContactPoint(request.getBioData().getPhoneNumber(), request.getBioData().getPhoneNumberCategory()));

        Extension educationextension = new Extension();
        educationextension.setUrl("http://hl7.org/fhir/StructureDefinition/patient-education-level");
        educationextension.setValue(new CodeableConcept().setText(request.getBioData().getLevelOfEducation()));

        Extension enrollmentAtExtension = new Extension();
        educationextension.setUrl("http://hl7.org/fhir/StructureDefinition/enrollment_at");
        educationextension.setValue(new DateTimeType(request.getDateOfEnrollment()));

        patient.addExtension(educationextension).addExtension(enrollmentAtExtension);
        if (!StringUtils.isEmpty(request.getQrCode())) {
            patient.addPhoto(createAttachment(request.getQrCode()));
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
        Bundle bundle = restApiUtil.getBatchRequest(String.format(GET_MEMBER_BY_IDENTITY_VALUE, FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL, request.getBioData().getIdentityType(), 
        FhirIdentifierConstants.IDENTITY_VALUE_SYSTEM_URL, request.getBioData().getIdentityValue())); // replace empty string with identifer system URL
        System.out.println(bundle);
        if (!bundle.getEntry().isEmpty()) {
            RelatedPerson member = (RelatedPerson) bundle.getEntry().getFirst().getResource();
            mapRelatedPerson(member, request);
            fhirUtils.setBundle(StringUtil.concatString(ResourceType.RelatedPerson.toString(), Constants.FORWARD_SLASH, member.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, member.getIdPart()),
                        Bundle.HTTPVerb.PUT, member, bundle, request.getProvenance());
            request.setMemberId(StringUtil.concatString(ResourceType.RelatedPerson.toString(), Constants.FORWARD_SLASH, member.getIdPart()));
            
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
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL)
            .setValue(request.getBioData().getIdentityType());
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.IDENTITY_VALUE_SYSTEM_URL)
            .setValue(request.getBioData().getIdentityValue());
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
            .setValue(request.getBioData().getVillage().getId().toString());
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
            .setValue(Constants.ENROLLED);
            
        relatedPerson.setName(List.of(createHumanName(request.getBioData().getFirstName(), request.getBioData().getMiddleName(), request.getBioData().getLastName())));
        // member.setPatient(new Reference(member.getPatientReference()));
        relatedPerson.setGender(Enumerations.AdministrativeGender.fromCode(request.getBioMetrics().getGender()));
        relatedPerson.setActive(true);
        relatedPerson.setBirthDate(request.getBioMetrics().getDateOfBirth());  // if age given data should be calculated.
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
            coverage.setType(fhirUtils.createCodeableConcept(request.getBioData().getInsuranceType()));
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
     * Creates HumanName where patients name details added.
     * 
     * @param firstName
     * @param middleName
     * @param lastName
     * @return HumanName
     */
    private HumanName createHumanName(String firstName, String middleName, String lastName) {
        HumanName name = new HumanName();
        name.setText(StringUtil.concatString(firstName, " ", lastName));
        List<StringType> givenNames = new ArrayList<>();
        givenNames.add(new StringType(firstName));
        if (!Objects.isNull(middleName)) {
            givenNames.add(new StringType(middleName));
        }
        givenNames.add(new StringType(lastName));
        name.setGiven(givenNames);
        return name;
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
        return response;
    }

    /**
     * Adds identifies for patient.
     * 
     * @param patient
     * @param request
     */
    private void addIdentifiersToPatient(Patient patient, EnrollmentRequestDTO request) {
        List<Identifier> identifiers = new ArrayList<>(); 
        if (!StringUtils.isEmpty(request.getBioData().getIdentityType())) {
            identifiers.add(new Identifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL)
                .setValue(request.getBioData().getIdentityType()));
        }
        if (!StringUtils.isEmpty(request.getBioData().getIdentityValue())) {
            identifiers.add(new Identifier().setSystem(FhirIdentifierConstants.IDENTITY_VALUE_SYSTEM_URL)
                .setValue(request.getBioData().getIdentityValue()));
        }
        if (!Objects.isNull(request.getBioData().getVillage()) && !Objects.isNull(request.getBioData().getVillage().getId())) {
            identifiers.add(new Identifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                .setValue(request.getBioData().getVillage().getId().toString()));
        }
        if (!StringUtils.isEmpty(request.getVirtualId())) {
            identifiers.add(new Identifier().setSystem(FhirIdentifierConstants.VIRTUAL_ID_SYSTEM_URL)
                .setValue(request.getVirtualId()));
        }
        identifiers.add(new Identifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
            .setValue(Constants.ENROLLED));
        patient.setIdentifier(identifiers);
    }

    /*
     * Creates Attachment resource for qrcode.
     */
    private Attachment createAttachment(String qrCode) {
        return new Attachment().setData(DatatypeConverter.parseBase64Binary(qrCode)).setCreation(new Date());
    }

}
