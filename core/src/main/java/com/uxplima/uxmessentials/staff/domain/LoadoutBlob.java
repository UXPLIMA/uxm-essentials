package com.uxplima.uxmessentials.staff.domain;

import java.util.Arrays;
import java.util.Objects;

public final class LoadoutBlob {

    private static final LoadoutBlob EMPTY = new LoadoutBlob(new byte[0]);

    private final byte[] bytes;

    private LoadoutBlob(byte[] bytes) {
        this.bytes = bytes;
    }

    public static LoadoutBlob empty() {
        return EMPTY;
    }

    public static LoadoutBlob of(byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        return bytes.length == 0 ? EMPTY : new LoadoutBlob(bytes.clone());
    }

    public boolean isEmpty() {
        return bytes.length == 0;
    }

    public byte[] bytes() {
        return bytes.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LoadoutBlob that && Arrays.equals(bytes, that.bytes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(bytes);
    }

    @Override
    public String toString() {
        return "LoadoutBlob[" + bytes.length + " bytes]";
    }
}
