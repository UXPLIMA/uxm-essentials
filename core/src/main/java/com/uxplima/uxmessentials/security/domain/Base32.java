package com.uxplima.uxmessentials.security.domain;

import java.util.Locale;
import java.util.Objects;

final class Base32 {

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private static final int BITS_PER_CHAR = 5;
    private static final int BITS_PER_BYTE = 8;
    private static final int BYTE_MASK = 0xFF;

    private Base32() {}

    static String encode(byte[] data) {
        Objects.requireNonNull(data, "data");
        StringBuilder out = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte b : data) {
            buffer = (buffer << BITS_PER_BYTE) | (b & BYTE_MASK);
            bitsLeft += BITS_PER_BYTE;
            while (bitsLeft >= BITS_PER_CHAR) {
                bitsLeft -= BITS_PER_CHAR;
                out.append(ALPHABET.charAt((buffer >> bitsLeft) & 0x1F));
            }
        }
        if (bitsLeft > 0) {
            out.append(ALPHABET.charAt((buffer << (BITS_PER_CHAR - bitsLeft)) & 0x1F));
        }
        return out.toString();
    }

    static byte[] decode(String encoded) {
        Objects.requireNonNull(encoded, "encoded");
        String cleaned = encoded.replace(" ", "").replace("=", "").toUpperCase(Locale.ROOT);
        byte[] out = new byte[cleaned.length() * BITS_PER_CHAR / BITS_PER_BYTE];
        int buffer = 0;
        int bitsLeft = 0;
        int index = 0;
        for (int i = 0; i < cleaned.length(); i++) {
            int value = ALPHABET.indexOf(cleaned.charAt(i));
            if (value < 0) {
                throw new IllegalArgumentException("not a Base32 character at position " + i);
            }
            buffer = (buffer << BITS_PER_CHAR) | value;
            bitsLeft += BITS_PER_CHAR;
            if (bitsLeft >= BITS_PER_BYTE) {
                bitsLeft -= BITS_PER_BYTE;
                out[index++] = (byte) ((buffer >> bitsLeft) & BYTE_MASK);
            }
        }
        return out;
    }
}
