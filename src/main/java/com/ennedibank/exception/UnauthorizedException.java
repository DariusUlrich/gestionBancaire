package com.ennedibank.exception;

/** Exception levée pour les accès non autorisés (401) */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
