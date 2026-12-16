package com.ampliedtech.attendance.exception;

import org.springframework.http.HttpStatus;

public class RequestNotFoundException extends ApiException {

    public RequestNotFoundException() {
        super("Request not found", HttpStatus.NOT_FOUND, "REQUEST_NOT_FOUND");
    }
}
