package com.mdtlabs.coreplatform.fhirmapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResponseErrorHandler;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;

/**
 * <p>
 * In this class handle errors of external APIs.
 * </p>
 *
 * @author Nandhakumar
 * @since 05 Feb 2024
 */
@Component
public class RestTemplateResponseErrorHandler implements ResponseErrorHandler {

    /**
     * This method is used to check error
     *
     * @param clientHttpResponse - Client response
     */
    @Override
    public boolean hasError(ClientHttpResponse clientHttpResponse) throws IOException {
        return clientHttpResponse.getStatusCode().isError();
    }

    /**
     * This method is used to handle rest template error
     *
     * @param clientHttpResponse - Client response
     */
    @Override
    public void handleError(ClientHttpResponse clientHttpResponse) throws IOException {
        HttpStatus statusCode = HttpStatus.INTERNAL_SERVER_ERROR;
        String errorMessage = extractErrorMessage(clientHttpResponse);
        if (clientHttpResponse != null)
            statusCode = (HttpStatus) clientHttpResponse.getStatusCode();

        switch (statusCode) {
            case CONFLICT:
                throw new DataConflictException(1006, errorMessage);
            case NOT_FOUND:
                throw new DataNotFoundException(1006, errorMessage);
            default:
                throw new BadRequestException(1006, errorMessage);
        }
    }

    /**
     * Get error message from client response
     *
     * @param clientHttpResponse - Client response
     * @return Error message
     */
    private String extractErrorMessage(ClientHttpResponse clientHttpResponse) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(clientHttpResponse.getBody(), StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.joining("\n"));
        }
    }

}
