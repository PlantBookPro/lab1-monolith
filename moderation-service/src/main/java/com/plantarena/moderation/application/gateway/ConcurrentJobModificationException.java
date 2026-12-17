package com.plantarena.moderation.application.gateway;

public class ConcurrentJobModificationException extends RuntimeException {

    public ConcurrentJobModificationException(String message) {
        super(message);
    }
}
