package com.ennedibank.exception;

/** Exception levée pour les requêtes invalides (400) */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
