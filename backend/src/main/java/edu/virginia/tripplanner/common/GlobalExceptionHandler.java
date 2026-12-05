package edu.virginia.tripplanner.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.sql.SQLException;
import java.util.Optional;
import org.springframework.dao.DataAccessException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    //400: @Valid failed on a request body
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(fe.getField(), fe.getDefaultMessage());
        }
        ErrorResponse body = new ErrorResponse(400, "Bad Request", "Please fix the highlighted fields", fieldErrors);
        return ResponseEntity.badRequest().body(body);
    }

    //400: body missing or not valid JSON
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "Request body is missing or malformed");
    }

    //Whatever a service decided (409 duplicate email, 403, 404, ...)
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException ex) {
        return build(ex.getStatus(), ex.getMessage());
    }

    // 401: wrong email or password (same message for both)
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuth(AuthenticationException ex) {
    // A DB/code failure during login also arrives as an AuthenticationException.
    // The user still gets a plain 401, but we log the real cause for ourselves.
        if (ex instanceof org.springframework.security.authentication.InternalAuthenticationServiceException) {
            log.error("Login failed because of an internal error", ex);
        }
        return build(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }

    //409: UNIQUE / PRIMARY KEY violation that slipped past our own checks
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ErrorResponse> handleDuplicate(DuplicateKeyException ex) {
        return build(HttpStatus.CONFLICT, "That record already exists");
    }

    //400: CHECK constraint or foreign key violation
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrity(DataIntegrityViolationException ex) {
        Optional<String> triggerMsg = triggerMessage(ex);
        if (triggerMsg.isPresent()) {
            return build(HttpStatus.BAD_REQUEST, triggerMsg.get());
        }
        log.warn("Constraint violation: {}", ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.BAD_REQUEST, "Some of the data is invalid");
    }
        //400: our triggers (SIGNAL SQLSTATE '45000'); anything else from the DB is a 500
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> handleDataAccess(DataAccessException ex) {
        Optional<String> triggerMsg = triggerMessage(ex);
        if (triggerMsg.isPresent()) {
            return build(HttpStatus.BAD_REQUEST, triggerMsg.get());
        }
        log.error("Database error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "A database error occurred");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, "Invalid value for " + ex.getName());
    }
    
    //Everything else
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception ex) {
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatusCode code = springError.getStatusCode();
            return build(HttpStatus.valueOf(code.value()), "Request could not be handled");
        }
        log.error("Unexpected error", ex);   
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong");
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(ErrorResponse.of(status, message));
    }
    private Optional<String> triggerMessage(Throwable t) {
        while (t != null) {
            if (t instanceof SQLException sql && "45000".equals(sql.getSQLState())) {
                String msg = sql.getMessage();
                return Optional.of(msg == null ? "Request rejected by the database": msg.replaceFirst("^\\(conn=\\d+\\)\\s*", ""));
            }
            t = t.getCause();
        }
        return Optional.empty();
    }
}