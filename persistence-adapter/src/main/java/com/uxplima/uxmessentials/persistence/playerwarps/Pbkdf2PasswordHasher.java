package com.uxplima.uxmessentials.persistence.playerwarps;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import java.util.Objects;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import com.uxplima.uxmessentials.playerwarps.application.port.PasswordHasher;
import com.uxplima.uxmessentials.playerwarps.domain.PasswordHash;

public final class Pbkdf2PasswordHasher implements PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 210_000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_LENGTH_BYTES = 16;

    private final SecureRandom random = new SecureRandom();

    @Override
    public PasswordHash hash(String plaintext) {
        Objects.requireNonNull(plaintext, "plaintext");
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        random.nextBytes(salt);
        byte[] digest = deriveDigest(plaintext, salt);
        Base64.Encoder encoder = Base64.getEncoder();
        return new PasswordHash(ALGORITHM, encoder.encodeToString(salt), encoder.encodeToString(digest));
    }

    @Override
    public boolean verify(String plaintext, PasswordHash against) {
        Objects.requireNonNull(plaintext, "plaintext");
        Objects.requireNonNull(against, "against");
        Base64.Decoder decoder = Base64.getDecoder();
        byte[] salt = decoder.decode(against.salt());
        byte[] expected = decoder.decode(against.hash());
        byte[] candidate = deriveDigest(plaintext, salt);
        return MessageDigest.isEqual(expected, candidate);
    }

    private static byte[] deriveDigest(String plaintext, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(plaintext.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException cryptoUnavailable) {
            throw new IllegalStateException(
                    "JDK is missing the mandatory " + ALGORITHM + " provider", cryptoUnavailable);
        } finally {
            spec.clearPassword();
        }
    }
}
