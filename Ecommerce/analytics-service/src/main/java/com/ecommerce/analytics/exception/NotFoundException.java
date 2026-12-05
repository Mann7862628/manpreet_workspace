package com.ecommerce.analytics.exception;

import org.springframework.http.HttpStatus;

public class NotFoundException extends ApiException {

    public NotFoundException(String resource, Object id) {
        super(HttpStatus.NOT_FOUND, "Not found", resource + " " + id + " not found");
    }
}
