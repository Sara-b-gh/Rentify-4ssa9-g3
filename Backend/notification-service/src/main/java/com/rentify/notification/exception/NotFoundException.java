package com.rentify.notification.exception;

/** Ressource introuvable : 404. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) { super(message); }
}
