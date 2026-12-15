package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.uxplima.uxmessentials.shared.application.port.IpTokens;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class IpHashing implements IpTokens {

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final byte[] key;

    public IpHashing(byte[] key) {
        Objects.requireNonNull(key, "key");
        if (key.length == 0) {
            throw new IllegalArgumentException("the ip-token key must not be empty");
        }
        this.key = key.clone();
    }

    @Override
    public String tokenFor(String ip) {
        Objects.requireNonNull(ip, "ip");
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(key, HMAC_ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(ip.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException cryptoUnavailable) {
            throw new IllegalStateException(
                    "JDK is missing the mandatory " + HMAC_ALGORITHM + " provider", cryptoUnavailable);
        }
    }
}
