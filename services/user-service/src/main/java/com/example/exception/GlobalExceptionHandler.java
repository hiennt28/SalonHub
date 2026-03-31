package com.example.exception;

import com.example.payload.response.ExceptionResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.context.request.WebRequest;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ExceptionResponse> handleUserNotFoundException(
        UserNotFoundException ex, WebRequest request) {

        log.warn("UserNotFoundException: {}", ex.getMessage());
        return buildResponse(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", ex.getMessage(), request);
    }


    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ExceptionResponse> handleUserAlreadyExistsException(
        UserAlreadyExistsException ex, WebRequest request) {

        log.warn("UserAlreadyExistsException: {}", ex.getMessage());
        return buildResponse(HttpStatus.CONFLICT, "USER_ALREADY_EXISTS", ex.getMessage(), request);
    }

    @ExceptionHandler(KeycloakException.class)
    public ResponseEntity<ExceptionResponse> handleKeycloakException(
        KeycloakException ex, WebRequest request) {

        log.error("KeycloakException [{}]: {}", ex.getStatus(), ex.getMessage());
        return buildResponse(ex.getStatus(), "KEYCLOAK_ERROR", ex.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ExceptionResponse> handleValidationException(
        MethodArgumentNotValidException ex, WebRequest request) {

        String details = ex.getBindingResult().getFieldErrors().stream()
            .map(FieldError::getDefaultMessage)
            .collect(Collectors.joining("; "));

        log.warn("Validation failed: {}", details);
        return buildResponse(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
            "Dữ liệu đầu vào không hợp lệ: " + details, request);
    }


    @ExceptionHandler(HttpClientErrorException.class)
    public ResponseEntity<ExceptionResponse> handleHttpClientError(
        HttpClientErrorException ex, WebRequest request) {

        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) status = HttpStatus.BAD_REQUEST;

        // Keycloak trả 401 khi sai credentials
        String errorCode = (status == HttpStatus.UNAUTHORIZED) ? "INVALID_CREDENTIALS" : "EXTERNAL_CLIENT_ERROR";
        String message   = (status == HttpStatus.UNAUTHORIZED)
            ? "Email hoặc mật khẩu không đúng"
            : "Lỗi khi giao tiếp với dịch vụ ngoài: " + ex.getStatusText();

        log.warn("HttpClientErrorException [{}]: {}", status, ex.getResponseBodyAsString());
        return buildResponse(status, errorCode, message, request);
    }


    @ExceptionHandler(HttpServerErrorException.class)
    public ResponseEntity<ExceptionResponse> handleHttpServerError(
        HttpServerErrorException ex, WebRequest request) {

        log.error("HttpServerErrorException [{}]: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
        return buildResponse(HttpStatus.BAD_GATEWAY, "EXTERNAL_SERVER_ERROR",
            "Dịch vụ ngoài (Keycloak) đang gặp sự cố, vui lòng thử lại sau.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ExceptionResponse> handleException(
        Exception ex, WebRequest request) {

        log.error("Unhandled exception", ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
            "Đã xảy ra lỗi không mong muốn, vui lòng thử lại sau.", request);
    }

    private ResponseEntity<ExceptionResponse> buildResponse(HttpStatus status,
                                                            String errorCode,
                                                            String message,
                                                            WebRequest request) {
        ExceptionResponse body = ExceptionResponse.of(
            status.value(),
            errorCode,
            message,
            request.getDescription(false).replace("uri=", "")
        );
        return ResponseEntity.status(status).body(body);
    }
}
