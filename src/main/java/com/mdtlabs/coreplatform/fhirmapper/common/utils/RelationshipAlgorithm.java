package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.fhirmapper.common.RelationshipConstants;

/**
 * Algorithm class To Predict the Relation
 *
 * @author Nandhakumar created on Jun 09, 2024
 */
@Component
public class RelationshipAlgorithm {

    /**
     * Predict the child Relation using mother head relation
     *
     * @param motherRelation mother Relation to Head
     * @return child Relation to head
     */
    public String getChildRelationshipFromMother(String motherRelation) {
        String relation = RelationshipConstants.CHILD;
        motherRelation = motherRelation.toLowerCase();

        if (containsAny(motherRelation, RelationshipConstants.GRANDPARENT_LOWER)) {
            relation = RelationshipConstants.GRANDCHILD;
        } else if (containsAny(motherRelation, RelationshipConstants.BROTHER, RelationshipConstants.SISTER)) {
            relation = RelationshipConstants.AUNTY;
        } else if (containsAny(motherRelation, RelationshipConstants.FATHER, RelationshipConstants.MOTHER)) {
            relation = RelationshipConstants.GRANDPARENT;
        } else if (containsAny(motherRelation, RelationshipConstants.SON, RelationshipConstants.DAUGHTER)) {
            relation = RelationshipConstants.BROTHER_SISTER;
        } else if (containsAny(motherRelation, RelationshipConstants.SPOUSE, RelationshipConstants.PARTNER,
                RelationshipConstants.HOUSEHOLD_HEAD, RelationshipConstants.HUSBAND)) {
            relation = RelationshipConstants.SON_DAUGHTER;
        }

        return relation;
    }

    /**
     * Check any String value Contains or not
     *
     * @param source Source Value
     * @param targets Target value
     * @return Boolean
     */
    private boolean containsAny(String source, String... targets) {
        for (String target : targets) {
            if (source.contains(target.toLowerCase())) {
                return Boolean.TRUE;
            }
        }
        return Boolean.FALSE;
    }

}
