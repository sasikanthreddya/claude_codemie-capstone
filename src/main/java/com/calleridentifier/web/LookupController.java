package com.calleridentifier.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.calleridentifier.domain.Messages;
import com.calleridentifier.service.LookupResult;
import com.calleridentifier.service.LookupService;
import com.calleridentifier.web.dto.ErrorResponse;
import com.calleridentifier.web.dto.LookupRequest;
import com.calleridentifier.web.dto.LookupResponse;

/**
 * CAL-2: {@code POST /api/contacts/lookup}. POST only, with the number in the JSON body, so the number never
 * appears in a URL, browser history or access log (NFR-006). There is deliberately no GET route.
 */
@RestController
public class LookupController {

    private final LookupService service;

    public LookupController(LookupService service) {
        this.service = service;
    }

    @PostMapping(path = "/api/contacts/lookup", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> lookup(@RequestBody(required = false) LookupRequest request) {
        // Missing body/property, JSON null or a non-string value all become null and are therefore invalid.
        String number = request != null && request.number() instanceof String s ? s : null;

        LookupResult result = service.lookup(number);
        return switch (result) {
            case LookupResult.Found found -> json(HttpStatus.OK, new LookupResponse(true, found.name(), null));
            case LookupResult.NotFound notFound -> json(HttpStatus.OK,
                    new LookupResponse(false, null, Messages.LOOKUP_NOT_FOUND));
            case LookupResult.Invalid invalid -> json(HttpStatus.BAD_REQUEST,
                    ErrorResponse.of("VALIDATION_ERROR", Messages.LOOKUP_INVALID_NUMBER));
        };
    }

    private static ResponseEntity<Object> json(HttpStatus status, Object body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
