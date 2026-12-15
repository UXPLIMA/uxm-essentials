package com.uxplima.uxmessentials.rest.socket;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Optional;

import com.uxplima.uxmessentials.rest.http.HttpRequest;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.HttpStatus;
import com.uxplima.uxmessentials.rest.http.Json;

public final class Handshake {

    private static final String MAGIC = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

    private static final String VERSION = "13";

    private Handshake() {}

    public static Optional<byte[]> acceptFor(HttpRequest request) {
        if (refusalFor(request).isPresent()) {
            return Optional.empty();
        }
        String key = request.header("sec-websocket-key").orElseThrow();
        String head = "HTTP/1.1 " + HttpStatus.SWITCHING_PROTOCOLS + " "
                + HttpStatus.reason(HttpStatus.SWITCHING_PROTOCOLS) + "\r\n"
                + "Upgrade: websocket\r\n"
                + "Connection: Upgrade\r\n"
                + "Sec-WebSocket-Accept: " + signatureOf(key) + "\r\n\r\n";
        return Optional.of(head.getBytes(StandardCharsets.ISO_8859_1));
    }

    public static Optional<HttpResponse> refusalFor(HttpRequest request) {
        if (!request.isWebSocketUpgrade()) {
            return Optional.of(Json.error(
                    HttpStatus.UPGRADE_REQUIRED,
                    "upgrade-required",
                    "this path is a WebSocket endpoint: connect with ws:// rather than http://"));
        }
        String version = request.header("sec-websocket-version").orElse("");
        if (!VERSION.equals(version.trim())) {
            return Optional.of(Json.error(
                    HttpStatus.BAD_REQUEST,
                    "bad-websocket-version",
                    "this server speaks WebSocket version " + VERSION,
                    "Sec-WebSocket-Version",
                    VERSION));
        }
        if (request.header("sec-websocket-key").orElse("").isBlank()) {
            return Optional.of(
                    Json.error(HttpStatus.BAD_REQUEST, "bad-handshake", "the handshake had no Sec-WebSocket-Key"));
        }
        return Optional.empty();
    }

    static String signatureOf(String key) {
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            byte[] hash = sha1.digest((key.trim() + MAGIC).getBytes(StandardCharsets.US_ASCII));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-1 is missing from this runtime", impossible);
        }
    }
}
