package com.uxplima.uxmessentials.shared.network;

public final class UnknownMessageTypeException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    private final byte wireTag;

    public UnknownMessageTypeException(byte wireTag) {
        super("unknown network message wire tag: " + wireTag);
        this.wireTag = wireTag;
    }

    public byte wireTag() {
        return wireTag;
    }
}
