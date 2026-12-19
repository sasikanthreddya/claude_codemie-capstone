package com.calleridentifier.web;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.calleridentifier.domain.Messages;
import com.calleridentifier.service.ContactService;
import com.calleridentifier.service.SaveResult;
import com.calleridentifier.web.dto.ErrorResponse;
import com.calleridentifier.web.dto.SaveContactRequest;
import com.calleridentifier.web.dto.SaveContactResponse;

/** The save route: {@code POST /api/contacts}. The lookup route lives in {@link LookupController} (CAL-2). */
@RestController
@RequestMapping("/api/contacts")
public class ContactController {

    private final ContactService service;

    public ContactController(ContactService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> save(@RequestBody(required = false) SaveContactRequest request) {
        // Missing body/property, JSON null or a non-string value all become null and are therefore invalid.
        String number = request != null && request.number() instanceof String s ? s : null;
        String name = request != null && request.name() instanceof String s ? s : null;

        SaveResult result = service.save(number, name);
        return switch (result) {
            case SaveResult.Saved saved -> json(HttpStatus.CREATED, new SaveContactResponse(
                    Messages.CONTACT_SAVED, new SaveContactResponse.Contact(saved.number(), saved.name())));
            case SaveResult.Duplicate duplicate -> json(HttpStatus.CONFLICT,
                    ErrorResponse.of("DUPLICATE_NUMBER", Messages.DUPLICATE_NUMBER));
            case SaveResult.Invalid invalid -> {
                Map<String, String> errors = new LinkedHashMap<>(); // number first (P-4)
                if (invalid.numberInvalid()) {
                    errors.put("number", Messages.INVALID_NUMBER);
                }
                if (invalid.nameInvalid()) {
                    errors.put("name", Messages.INVALID_NAME);
                }
                yield json(HttpStatus.BAD_REQUEST,
                        new ErrorResponse("VALIDATION_ERROR", Messages.VALIDATION_SUMMARY, errors));
            }
        };
    }

    private static ResponseEntity<Object> json(HttpStatus status, Object body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
