package com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata;

import java.util.Arrays;
import java.util.Objects;

public final class TagPayload {

    private final byte[] bytes;

    public TagPayload(byte[] bytes) {
        this.bytes = Objects.requireNonNull(bytes, "bytes").clone();
    }

    public byte[] bytes() {
        return bytes.clone();
    }

    int length() {
        return bytes.length;
    }

    byte[] shared() {
        return bytes;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TagPayload payload && Arrays.equals(bytes, payload.bytes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(bytes);
    }

    @Override
    public String toString() {
        return "TagPayload[" + bytes.length + " bytes]";
    }
}
