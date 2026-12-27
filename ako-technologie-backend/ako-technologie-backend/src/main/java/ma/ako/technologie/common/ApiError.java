package ma.ako.technologie.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(boolean success, String message, Map<String, String> errors, String errorId) {
    public static ApiError of(String message) {
        return new ApiError(false, message, null, null);
    }
    public static ApiError of(String message, Map<String, String> errors) {
        return new ApiError(false, message, errors, null);
    }
    /** For unexpected failures: the same id is written to the server log. */
    public static ApiError incident(String message, String errorId) {
        return new ApiError(false, message, null, errorId);
    }
}
