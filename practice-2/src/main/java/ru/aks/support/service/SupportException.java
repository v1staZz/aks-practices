package ru.aks.support.service;

public class SupportException extends RuntimeException {
    public enum Reason {
        INVALID_INPUT, NOT_FOUND, CONFLICT
    }

    private final Reason reason;

    public SupportException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
