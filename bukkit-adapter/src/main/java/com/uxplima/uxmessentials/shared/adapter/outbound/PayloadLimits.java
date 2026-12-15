package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.io.DataInputStream;
import java.io.IOException;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PayloadLimits {

    public static final int MAX_SLOTS = 4096;

    public static final int MAX_ENTRIES = 4096;

    public static final int MAX_ITEM_BYTES = 8 * 1024 * 1024;

    private PayloadLimits() {}

    public static int slots(int raw) {
        return Math.clamp(raw, 0, MAX_SLOTS);
    }

    public static int entries(int raw) {
        return Math.clamp(raw, 0, MAX_ENTRIES);
    }

    public static byte[] readItemBytes(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 0 || length > MAX_ITEM_BYTES) {
            throw new IOException("stored item declares an impossible length: " + length);
        }
        return in.readNBytes(length);
    }
}
