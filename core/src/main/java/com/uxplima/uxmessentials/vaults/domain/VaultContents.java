package com.uxplima.uxmessentials.vaults.domain;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

public final class VaultContents {

    private static final VaultContents EMPTY = new VaultContents(new byte[0]);

    private final byte[] payload;

    private VaultContents(byte[] payload) {
        this.payload = payload;
    }

    public static VaultContents empty() {
        return EMPTY;
    }

    public static VaultContents of(byte[] payload) {
        Objects.requireNonNull(payload, "payload");
        return payload.length == 0 ? EMPTY : new VaultContents(payload.clone());
    }

    public boolean isEmpty() {
        return payload.length == 0;
    }

    public Optional<byte[]> payload() {
        return isEmpty() ? Optional.empty() : Optional.of(payload.clone());
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof VaultContents contents && Arrays.equals(payload, contents.payload);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(payload);
    }
}
