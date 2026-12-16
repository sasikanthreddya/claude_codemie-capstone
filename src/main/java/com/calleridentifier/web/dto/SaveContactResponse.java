package com.calleridentifier.web.dto;

/** 201 body: {@code { "message": "Contact saved", "contact": { "number": ..., "name": ... } }}. */
public record SaveContactResponse(String message, Contact contact) {

    public record Contact(String number, String name) {
    }
}
