package com.uxplima.uxmessentials.shared.domain;

public final class InvalidNameException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    private final int maxLength;

    public InvalidNameException(String message, int maxLength) {
        super(message);
        this.maxLength = maxLength;
    }

    public int maxLength() {
        return maxLength;
    }
}
