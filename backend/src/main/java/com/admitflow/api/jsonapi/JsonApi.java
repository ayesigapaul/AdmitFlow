package com.admitflow.api.jsonapi;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

/**
 * The small set of JSON:API v1.1 building blocks we use (docs/design/api-conventions.md).
 * Hand-written on purpose: plain records, so every teammate can read and explain them.
 */
public final class JsonApi {

    public static final String MEDIA_TYPE = "application/vnd.api+json";
    public static final MediaType MEDIA = MediaType.valueOf(MEDIA_TYPE);

    private JsonApi() {
    }

    /** JSON:API: a POST with the wrong resource type is a 409. */
    public static void requireType(String actual, String expected) {
        if (!expected.equals(actual)) {
            throw new ApiException(HttpStatus.CONFLICT, "TYPE_MISMATCH", "Wrong resource type",
                    "This endpoint creates resources of type '" + expected + "'.");
        }
    }

    /** Top-level document. {@code data} is one {@link Resource} or a list of them, and is always written: an empty list is {@code []}. */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public record Document(@JsonInclude(JsonInclude.Include.ALWAYS) Object data, List<Resource> included) {
        public static Document of(Resource data) {
            return new Document(data, List.of());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public record Resource(String type, String id, Map<String, Object> attributes,
                           Map<String, Relationship> relationships) {
    }

    /** {@code data} is one {@link Identifier}, a list of them, or null. */
    public record Relationship(Object data) {
    }

    public record Identifier(String type, String id) {
    }

    /** Error document: {@code {"errors": [...]}}. Never contains submitted values (BRD A.4). */
    public record Errors(List<Error> errors) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Error(String id, String status, String code, String title, String detail,
                        Map<String, String> source) {
    }
}
