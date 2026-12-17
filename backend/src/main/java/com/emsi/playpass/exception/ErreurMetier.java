package com.emsi.playpass.exception;

import org.springframework.http.HttpStatus;

public class ErreurMetier extends RuntimeException {
    public final HttpStatus code;
    public final String champ;

    public ErreurMetier(HttpStatus code, String champ, String message) {
        super(message);
        this.code = code;
        this.champ = champ;
    }
}
