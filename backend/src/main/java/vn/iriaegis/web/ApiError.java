package vn.iriaegis.web;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

public class ApiError extends RuntimeException {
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
    }
}
