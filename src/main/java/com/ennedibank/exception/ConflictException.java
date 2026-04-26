package com.ennedibank.exception;

/** Exception levée pour les conflits de données (409) */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
