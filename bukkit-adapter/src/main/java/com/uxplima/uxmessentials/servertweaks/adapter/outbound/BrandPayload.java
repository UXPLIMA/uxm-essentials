package com.uxplima.uxmessentials.servertweaks.adapter.outbound;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

final class BrandPayload {

    private static final int CONTINUATION_BIT = 0x80;

    private static final int SEGMENT_BITS = 0x7F;

    private BrandPayload() {}

    static byte[] encode(String brand) {
        Objects.requireNonNull(brand, "brand");
        byte[] utf8 = brand.getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream(utf8.length + 5);
        writeVarInt(buffer, utf8.length);
        buffer.write(utf8, 0, utf8.length);
        return buffer.toByteArray();
    }

    private static void writeVarInt(ByteArrayOutputStream buffer, int value) {
        int remaining = value;
        while ((remaining & ~SEGMENT_BITS) != 0) {
            buffer.write((remaining & SEGMENT_BITS) | CONTINUATION_BIT);
            remaining >>>= 7;
        }
        buffer.write(remaining);
    }
}
