package com.mdtlabs.coreplatform.fhirmapper.common.exception;

import tools.jackson.core.JacksonException;

/**
 * Thrown when pregnancy info codings cannot be serialized to JSON.
 */
public class PregnancyInfoSerializationException extends RuntimeException {

    public PregnancyInfoSerializationException(String message, JacksonException cause) {
        super(message, cause);
    }
}
