package com.admitflow.api.jsonapi;

import org.springframework.http.HttpStatus;

/**
 * The one "not found" answer. A record that belongs to another institution must get exactly this, so the caller
 * cannot tell it exists (BRD A.2, AC-1). Never answer 403 for another institution's record.
 */
public class NotFoundException extends ApiException {

    public NotFoundException() {
        super(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found", "The requested record does not exist.");
    }
}
