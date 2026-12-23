package com.helpdesk.controller;

import com.helpdesk.exception.BadRequestException;
import com.helpdesk.exception.DuplicateResourceException;
import com.helpdesk.exception.ResourceNotFoundException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Central error mapping. Every error body has the shape {"status": int, "message": string[, "errors": {field: msg}]}.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(BadRequestException.class)
  ResponseEntity<Object> badRequest(BadRequestException e) {
    return build(HttpStatus.BAD_REQUEST, e.getMessage(), null);
  }

  @ExceptionHandler(BadCredentialsException.class)
  ResponseEntity<Object> badCredentials(BadCredentialsException e) {
    return build(HttpStatus.UNAUTHORIZED, e.getMessage(), null);
  }

  @ExceptionHandler(AuthenticationException.class)
  ResponseEntity<Object> unauthenticated(AuthenticationException e) {
    return build(HttpStatus.UNAUTHORIZED, "Authentication required", null);
  }

  @ExceptionHandler(AccessDeniedException.class)
  ResponseEntity<Object> forbidden(AccessDeniedException e) {
    return build(HttpStatus.FORBIDDEN, "You do not have permission to perform this action", null);
  }

  @ExceptionHandler(ResourceNotFoundException.class)
  ResponseEntity<Object> notFound(ResourceNotFoundException e) {
    return build(HttpStatus.NOT_FOUND, e.getMessage(), null);
  }

  @ExceptionHandler(DuplicateResourceException.class)
  ResponseEntity<Object> duplicate(DuplicateResourceException e) {
    return build(HttpStatus.CONFLICT, e.getMessage(), null);
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<Object> integrity(DataIntegrityViolationException e) {
    log.warn("Data integrity violation", e);
    return build(HttpStatus.CONFLICT, "The request conflicts with existing data", null);
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<Object> unexpected(Exception e) {
    log.error("Unexpected error", e);
    return build(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error", null);
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    Map<String, String> errors = new LinkedHashMap<>();
    ex.getBindingResult().getFieldErrors().forEach(f -> errors.putIfAbsent(f.getField(), f.getDefaultMessage()));
    String message = "Validation failed";
    if (!errors.isEmpty()) {
      Map.Entry<String, String> first = errors.entrySet().iterator().next();
      message = "Validation failed: " + first.getKey() + " " + first.getValue();
    }
    return build(HttpStatus.BAD_REQUEST, message, errors);
  }

  @Override
  protected ResponseEntity<Object> handleHttpMessageNotReadable(
      HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    return build(HttpStatus.BAD_REQUEST, "Malformed or missing request body", null);
  }

  /** Gives Spring MVC's own errors (405, 415, 404 for unknown paths, ...) the same JSON shape. */
  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
    HttpStatus resolved = HttpStatus.resolve(statusCode.value());
    String reason = resolved != null ? resolved.getReasonPhrase() : "Request failed";
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("status", statusCode.value());
    payload.put("message", reason);
    return new ResponseEntity<>(payload, headers, statusCode);
  }

  private ResponseEntity<Object> build(HttpStatus status, String message, @Nullable Map<String, String> errors) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("status", status.value());
    payload.put("message", message);
    if (errors != null && !errors.isEmpty()) payload.put("errors", errors);
    return new ResponseEntity<>(payload, status);
  }
}
