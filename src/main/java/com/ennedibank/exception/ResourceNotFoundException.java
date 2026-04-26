package com.ennedibank.exception;

/** Exception levée quand une ressource est introuvable (404) */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
