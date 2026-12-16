package com.calleridentifier.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.calleridentifier.domain.Messages;
import com.calleridentifier.web.dto.ErrorResponse;

/**
 * Maps every failure to a safe, fixed JSON body. Stack traces, SQL and database messages never reach
 * the client, and nothing derived from the request (number, name, body) is logged: only exception
 * class names are, because exception messages from the database layer can contain the submitted values.
 *
 * <p>Other standard MVC problems (404, 405, ...) keep Spring's default status handling through
 * {@link ResponseEntityExceptionHandler}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return json(HttpStatus.BAD_REQUEST, ErrorResponse.of("BAD_REQUEST", Messages.BAD_REQUEST));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return json(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                ErrorResponse.of("UNSUPPORTED_MEDIA_TYPE", Messages.UNSUPPORTED_MEDIA_TYPE));
    }

    /** Database unavailable, pool exhausted or lock/query timeout: 503, never a false "duplicate". */
    @ExceptionHandler({DataAccessResourceFailureException.class, PessimisticLockingFailureException.class,
            QueryTimeoutException.class})
    public ResponseEntity<Object> handleDatabaseBusy(Exception ex) {
        logSafely("Database unavailable or busy", ex);
        return json(HttpStatus.SERVICE_UNAVAILABLE, ErrorResponse.of("SERVICE_BUSY", Messages.SERVICE_BUSY));
    }

    /**
     * Fall-through for everything else (DR-2). In particular a constraint violation that is not a
     * unique-key violation, such as a CHECK failure (SQLSTATE 23513), is NOT a duplicate: it reaches this
     * method and becomes a generic 500. The service validates both fields identically to the CHECKs, so
     * this path is unreachable through the API; it only guards against future drift.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex) {
        logSafely("Unexpected error", ex);
        return json(HttpStatus.INTERNAL_SERVER_ERROR, ErrorResponse.of("INTERNAL_ERROR", Messages.INTERNAL_ERROR));
    }

    private static void logSafely(String what, Exception ex) {
        Throwable root = ex;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        log.error("{} (exception={}, rootCause={})", what, ex.getClass().getName(), root.getClass().getName());
    }

    private static ResponseEntity<Object> json(HttpStatus status, ErrorResponse body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
