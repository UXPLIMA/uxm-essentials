package com.uxplima.uxmessentials.security.domain;

import java.nio.ByteBuffer;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Objects;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class TotpCode {

    private static final long TIME_STEP_SECONDS = 30L;

    private static final int DIGITS = 6;

    private static final int DIGITS_MODULUS = 1_000_000;

    private static final String HMAC_ALGORITHM = "HmacSHA1";

    public static final long NO_STEP = Long.MIN_VALUE;

    private TotpCode() {}

    public static String generate(TwoFactorSecret secret, Instant at) {
        Objects.requireNonNull(secret, "secret");
        Objects.requireNonNull(at, "at");
        return codeForCounter(secret, counter(at));
    }

    public static boolean verify(TwoFactorSecret secret, String candidate, Instant at, int window) {
        return matchingStep(secret, candidate, at, window) != NO_STEP;
    }

    public static long matchingStep(TwoFactorSecret secret, String candidate, Instant at, int window) {
        Objects.requireNonNull(secret, "secret");
        Objects.requireNonNull(candidate, "candidate");
        Objects.requireNonNull(at, "at");
        if (window < 0) {
            throw new IllegalArgumentException("window must not be negative: " + window);
        }
        String normalised = candidate.replace(" ", "");
        long base = counter(at);
        long matched = NO_STEP;
        for (long step = base - window; step <= base + window; step++) {
            if (constantTimeEquals(codeForCounter(secret, step), normalised)) {
                matched = step;
            }
        }
        return matched;
    }

    private static long counter(Instant at) {
        return Math.floorDiv(at.getEpochSecond(), TIME_STEP_SECONDS);
    }

    private static String codeForCounter(TwoFactorSecret secret, long counter) {
        byte[] hmac = hmacSha1(
                secret.keyBytes(),
                ByteBuffer.allocate(Long.BYTES).putLong(counter).array());
        int offset = hmac[hmac.length - 1] & 0x0F;
        int binary = ((hmac[offset] & 0x7F) << 24)
                | ((hmac[offset + 1] & 0xFF) << 16)
                | ((hmac[offset + 2] & 0xFF) << 8)
                | (hmac[offset + 3] & 0xFF);
        return zeroPad(binary % DIGITS_MODULUS);
    }

    private static byte[] hmacSha1(byte[] key, byte[] message) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(key, HMAC_ALGORITHM));
            return mac.doFinal(message);
        } catch (NoSuchAlgorithmException | InvalidKeyException cryptoUnavailable) {
            throw new IllegalStateException(
                    "JDK is missing the mandatory " + HMAC_ALGORITHM + " provider", cryptoUnavailable);
        }
    }

    private static String zeroPad(int value) {
        String raw = Integer.toString(value);
        if (raw.length() >= DIGITS) {
            return raw;
        }
        StringBuilder padded = new StringBuilder(DIGITS);
        for (int i = raw.length(); i < DIGITS; i++) {
            padded.append('0');
        }
        return padded.append(raw).toString();
    }

    private static boolean constantTimeEquals(String expected, String candidate) {
        return MessageDigest.isEqual(
                expected.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                candidate.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
