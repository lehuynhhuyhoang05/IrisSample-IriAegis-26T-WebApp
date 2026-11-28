package vn.iriaegis.web;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

public class ApiError extends RuntimeException {
    private static final Logger LOG = LoggerFactory.getLogger(ApiError.class);

    private final int status;
    private final String code;

    public ApiError(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public static ApiError invalid(String message) {
        return new ApiError(422, "VALIDATION_ERROR", message);
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }

    @RestControllerAdvice
    static class Handler {
        @ExceptionHandler(ApiError.class)
        ResponseEntity<Map<String, Object>> handle(ApiError error) {
            return ResponseEntity.status(error.status)
                    .body(Map.of("error", Map.of("code", error.code, "message", error.getMessage())));
        }

        @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
                MissingServletRequestPartException.class, MissingServletRequestParameterException.class,
                MaxUploadSizeExceededException.class})
        ResponseEntity<Map<String, Object>> malformed(Exception error) {
            return handle(invalid("Dữ liệu yêu cầu không đúng định dạng."));
        }

        @ExceptionHandler(Exception.class)
        ResponseEntity<Map<String, Object>> unexpected(Exception error) {
            if (error instanceof ErrorResponse springError) {
                int status = springError.getStatusCode().value();
                String code = status == 404 ? "NOT_FOUND"
                        : status == 405 ? "METHOD_NOT_ALLOWED"
                        : status == 415 ? "UNSUPPORTED_MEDIA_TYPE" : "HTTP_ERROR";
                return handle(new ApiError(status, code, "Yêu cầu HTTP không được hỗ trợ."));
            }
            LOG.error("Unhandled server error (requestId={}, type={})",
                    MDC.get(RequestIdFilter.MDC_KEY), error.getClass().getSimpleName());
            return ResponseEntity.status(500)
                    .body(Map.of("error", Map.of("code", "INTERNAL_ERROR", "message", "Đã xảy ra lỗi hệ thống. Vui lòng thử lại.")));
        }
    }
}
