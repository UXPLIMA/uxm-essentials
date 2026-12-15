package com.uxplima.uxmessentials.rest.http;

import java.io.Serial;

public final class HttpException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int status;

    public HttpException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
