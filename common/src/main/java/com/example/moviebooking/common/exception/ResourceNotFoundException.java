package com.example.moviebooking.common.exception;

import com.example.moviebooking.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, ErrorCode.RESOURCE_NOT_FOUND, message);
    }

    public ResourceNotFoundException(String resource, Object id) {
        super(HttpStatus.NOT_FOUND, ErrorCode.RESOURCE_NOT_FOUND,
                "%s with id '%s' was not found".formatted(resource, id));
    }
}
