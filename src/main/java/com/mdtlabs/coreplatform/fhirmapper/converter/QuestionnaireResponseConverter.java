package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.Phq4DTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.Phq4MentalHealthDTO;

import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.QuestionnaireResponse;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Objects;

/**
 * <p>
 * Converts to FHIR Questionnaire response based on given metal
 * health questions and answers
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-12
 */
@Component
public class QuestionnaireResponseConverter {

    /**
     * Converts to FHIR Questionnaire Response entity based on given PHQ4
     * questions and answers
     *
     * @param phq4DTO     The mental health details to convert
     * @param date        The mental health questions recorded time
     *
     * @return Converted FHIR Questionnaire Response entity.
     */
    public QuestionnaireResponse createQuestionnaireResponse(Phq4DTO phq4DTO, Date date) {
        QuestionnaireResponse questionnaireResponse = new QuestionnaireResponse();
        questionnaireResponse.setStatus(QuestionnaireResponse.QuestionnaireResponseStatus.COMPLETED);
        questionnaireResponse.setAuthoredElement(new DateTimeType(date));

        for (Phq4MentalHealthDTO phq4MentalHealthDTO: phq4DTO.getPhq4MentalHealth()) {
            String question = phq4MentalHealthDTO.getQuestions();
            String code = MetaCodeConstants.MENTAL_QUESTION_CODE_MAP.get(question);

            if (Objects.nonNull(code)) {
                questionnaireResponse.addItem()
                        .setLinkId(String.valueOf(phq4MentalHealthDTO.getQuestionId()))
                        .setText(question)
                        .addAnswer()
                        .setValue(new Coding().setCode(code).setDisplay(phq4MentalHealthDTO.getAnswer()));
            }
        }

        return questionnaireResponse;
    }

    /**
     * Set Questionnaire Response source details using patient
     * and related person
     *
     * @param questionnaireResponse     Fhir Questionnaire Response entity
     * @param patient                   Fhir Patient entity
     * @param relatedPerson             Fhir Related Person entity
     *
     */
    public void setReference(QuestionnaireResponse questionnaireResponse, Patient patient,
                                                RelatedPerson relatedPerson) {
        if (Objects.nonNull(patient) && Objects.nonNull(patient.getIdPart())) {
            questionnaireResponse.setSource(new Reference(
                    String.format(FhirConstants.PATIENT_ID, patient.getIdPart())));
        } else if (Objects.nonNull(patient)) {
            questionnaireResponse.setSource(new Reference(FhirConstants.PATIENT_IDENTIFIER_URL));
        } else if (Objects.nonNull(relatedPerson) && Objects.nonNull(relatedPerson.getIdPart())) {
            questionnaireResponse.setSource(new Reference(
                    String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart())));
        }
        else if (Objects.nonNull(relatedPerson)) {
            questionnaireResponse.setSource(new Reference(FhirConstants.RELATED_PERSON_IDENTIFIER_URL));
        }
    }
}
