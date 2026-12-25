package com.customer_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class EmailIdAlreadyExists extends RuntimeException {

    public EmailIdAlreadyExists(String msg) {
        super(msg);
    }
}
