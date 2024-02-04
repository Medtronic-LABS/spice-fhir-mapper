package com.mdtlabs.coreplatform.fhirservice;

import java.io.IOException;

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

    @Override
    public boolean hasError(ClientHttpResponse clientHttpResponse) throws IOException {
        return clientHttpResponse.getStatusCode().isError();
    }

    @Override
    public void handleError(ClientHttpResponse clientHttpResponse) throws IOException {
        HttpStatus statusCode = HttpStatus.INTERNAL_SERVER_ERROR;
        if (clientHttpResponse != null)
            statusCode = (HttpStatus) clientHttpResponse.getStatusCode();

        switch (statusCode) {
            case CONFLICT:
                throw new DataConflictException(1006);
            case NOT_FOUND:
                throw new DataNotFoundException(1006);
            default:
                throw new BadRequestException(1006);
        }
    }

}
