package com.uxplima.uxmessentials.shared.network;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.LongSupplier;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FrameSeal {

    private static final String ALGORITHM = "HmacSHA256";
    private static final int MAC_BYTES = 32;

    private static final byte[] DOMAIN = "uxm-bus-v1".getBytes(StandardCharsets.US_ASCII);

    public static final int TRAILER_BYTES = Long.BYTES + MAC_BYTES;

    public static final Duration CLOCK_TOLERANCE = Duration.ofSeconds(60);

    private final SecretKeySpec key;
    private final LongSupplier clock;

    public FrameSeal(BusSecret secret, LongSupplier clock) {
        Objects.requireNonNull(secret, "secret");
        if (!secret.usable()) {
            throw new IllegalArgumentException("the bus secret is blank or too short to sign with");
        }
        this.key = new SecretKeySpec(secret.key(), ALGORITHM);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public byte[] seal(byte[] frame) {
        Objects.requireNonNull(frame, "frame");
        byte[] sealed = Arrays.copyOf(frame, frame.length + TRAILER_BYTES);
        ByteBuffer.wrap(sealed, frame.length, Long.BYTES).putLong(clock.getAsLong());
        byte[] signature = sign(sealed, frame.length + Long.BYTES);
        System.arraycopy(signature, 0, sealed, frame.length + Long.BYTES, MAC_BYTES);
        return sealed;
    }

    public Check check(byte[] sealed) {
        Objects.requireNonNull(sealed, "sealed");
        if (sealed.length <= TRAILER_BYTES) {
            return Check.SIGNATURE;
        }
        int signed = sealed.length - MAC_BYTES;
        byte[] expected = sign(sealed, signed);
        byte[] actual = Arrays.copyOfRange(sealed, signed, sealed.length);
        if (!MessageDigest.isEqual(expected, actual)) {
            return Check.SIGNATURE;
        }
        long sealedAt = ByteBuffer.wrap(sealed, signed - Long.BYTES, Long.BYTES).getLong();
        long drift = Math.abs(clock.getAsLong() - sealedAt);
        return drift < 0 || drift > CLOCK_TOLERANCE.toMillis() ? Check.CLOCK : Check.TRUSTED;
    }

    public static byte[] frame(byte[] sealed) {
        Objects.requireNonNull(sealed, "sealed");
        return Arrays.copyOf(sealed, Math.max(0, sealed.length - TRAILER_BYTES));
    }

    private byte[] sign(byte[] bytes, int length) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            mac.update(DOMAIN);
            mac.update(bytes, 0, length);
            return mac.doFinal();
        } catch (NoSuchAlgorithmException | InvalidKeyException cryptoUnavailable) {
            throw new IllegalStateException(
                    "JDK is missing the mandatory " + ALGORITHM + " provider", cryptoUnavailable);
        }
    }

    public enum Check {
        TRUSTED,
        SIGNATURE,
        CLOCK
    }
}
