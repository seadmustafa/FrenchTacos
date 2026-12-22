package al.frenchtacos.loyalty.common;

import java.util.Map;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Gabim i pritshëm biznesi. {@code code} është kontrata me frontend-in, që e përkthen në gjuhën e klientit. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final transient Map<String, Object> details;

    public ApiException(HttpStatus status, String code, Map<String, Object> details) {
        super(code);
        this.status = status;
        this.code = code;
        this.details = details;
    }

    public static ApiException badRequest(String code) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, Map.of());
    }

    public static ApiException unauthorized(String code) {
        return new ApiException(HttpStatus.UNAUTHORIZED, code, Map.of());
    }

    public static ApiException notFound(String code) {
        return new ApiException(HttpStatus.NOT_FOUND, code, Map.of());
    }

    public static ApiException conflict(String code) {
        return new ApiException(HttpStatus.CONFLICT, code, Map.of());
    }

    public static ApiException tooMany(String code, long retryAfterSeconds) {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, code, Map.of("retryAfterSeconds", retryAfterSeconds));
    }
}
