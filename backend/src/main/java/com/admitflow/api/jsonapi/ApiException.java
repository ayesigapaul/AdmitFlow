package com.admitflow.api.jsonapi;

import org.springframework.http.HttpStatus;

/**
 * Throw this from any service to answer with a JSON:API error.
 * {@code detail} is shown to the caller: never put names, phones, dates of birth, marks or categories in it.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final String title;

    public ApiException(HttpStatus status, String code, String title, String detail) {
        super(detail);
        this.status = status;
        this.code = code;
        this.title = title;
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public String title() {
        return title;
    }
}
