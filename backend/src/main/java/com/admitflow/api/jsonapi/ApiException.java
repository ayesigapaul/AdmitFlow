package com.admitflow.api.jsonapi;

import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * Throw this from any service to answer with a JSON:API error.
 * {@code detail} is shown to the caller: never put names, phones, dates of birth, marks or categories in it.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final String title;
    private final Map<String, String> source;

    public ApiException(HttpStatus status, String code, String title, String detail) {
        this(status, code, title, detail, null);
    }

    /** {@code source} names the faulty part: {@code Map.of("pointer", "/data/...")} or {@code Map.of("parameter", "...")}. */
    public ApiException(HttpStatus status, String code, String title, String detail, Map<String, String> source) {
        super(detail);
        this.status = status;
        this.code = code;
        this.title = title;
        this.source = source;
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

    public Map<String, String> source() {
        return source;
    }
}
