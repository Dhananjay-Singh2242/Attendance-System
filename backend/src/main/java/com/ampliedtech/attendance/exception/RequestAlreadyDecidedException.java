package com.ampliedtech.attendance.exception;

import org.springframework.http.HttpStatus;

public class RequestAlreadyDecidedException extends ApiException {

    public RequestAlreadyDecidedException() {
        super("This request has already been handled", HttpStatus.CONFLICT, "REQUEST_ALREADY_DECIDED");
    }
}
