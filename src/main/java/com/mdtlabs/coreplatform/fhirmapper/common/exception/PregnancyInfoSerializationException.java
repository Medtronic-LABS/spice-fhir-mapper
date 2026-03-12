package com.mdtlabs.coreplatform.fhirmapper.common.exception;

import com.fasterxml.jackson.core.JsonProcessingException;

/**
 * Thrown when pregnancy info codings cannot be serialized to JSON.
 */
public class PregnancyInfoSerializationException extends RuntimeException {

    public PregnancyInfoSerializationException(String message, JsonProcessingException cause) {
        super(message, cause);
    }
}
