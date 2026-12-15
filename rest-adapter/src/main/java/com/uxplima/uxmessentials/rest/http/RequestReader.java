package com.uxplima.uxmessentials.rest.http;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class RequestReader {

    static final int MAX_HEAD_BYTES = 8 * 1024;

    static final int MAX_HEADERS = 100;

    static final int MAX_BODY_BYTES = 64 * 1024;

    private RequestReader() {}

    public static HttpRequest read(InputStream stream) throws IOException {
        String head = readHead(stream);
        String[] lines = head.split("\r\n");
        if (lines.length == 0 || lines[0].isBlank()) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "empty request line");
        }
        RequestLine line = parseRequestLine(lines[0]);
        Map<String, String> headers = parseHeaders(lines);
        String body = readBody(stream, headers);
        return new HttpRequest(line.method(), line.path(), line.query(), headers, body);
    }

    private static String readHead(InputStream stream) throws IOException {
        StringBuilder head = new StringBuilder();
        int consecutive = 0;
        for (int read = 0; read < MAX_HEAD_BYTES; read++) {
            int next = stream.read();
            if (next < 0) {
                throw new HttpException(HttpStatus.BAD_REQUEST, "the connection ended mid-request");
            }
            head.append((char) next);
            if (next == '\n') {
                consecutive++;
                if (consecutive == 2) {
                    return head.toString();
                }
            } else if (next != '\r') {
                consecutive = 0;
            }
        }
        throw new HttpException(HttpStatus.PAYLOAD_TOO_LARGE, "the request head is longer than " + MAX_HEAD_BYTES);
    }

    private static RequestLine parseRequestLine(String line) {
        String[] parts = line.trim().split(" ", -1);
        if (parts.length != 3) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "malformed request line");
        }
        String target = parts[1];
        int question = target.indexOf('?');
        String path = question < 0 ? target : target.substring(0, question);
        Map<String, String> query = question < 0 ? Map.of() : parseQuery(target.substring(question + 1));
        if (!path.startsWith("/")) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "the path must start with a slash");
        }
        return new RequestLine(parts[0].toUpperCase(Locale.ROOT), path, query);
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> query = new HashMap<>();
        for (String pair : raw.split("&", -1)) {
            if (pair.isEmpty()) {
                continue;
            }
            int equals = pair.indexOf('=');
            String name = equals < 0 ? pair : pair.substring(0, equals);
            String value = equals < 0 ? "" : pair.substring(equals + 1);
            query.put(decode(name), decode(value));
        }
        return query;
    }

    private static String decode(String raw) {
        try {
            return URLDecoder.decode(raw, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException malformed) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "malformed percent-encoding in the query string");
        }
    }

    private static Map<String, String> parseHeaders(String[] lines) {
        Map<String, String> headers = new HashMap<>();
        for (int at = 1; at < lines.length; at++) {
            String line = lines[at];
            if (line.isEmpty()) {
                continue;
            }
            if (headers.size() >= MAX_HEADERS) {
                throw new HttpException(HttpStatus.PAYLOAD_TOO_LARGE, "more than " + MAX_HEADERS + " headers");
            }
            int colon = line.indexOf(':');
            if (colon <= 0) {
                throw new HttpException(HttpStatus.BAD_REQUEST, "malformed header line");
            }
            headers.put(
                    line.substring(0, colon).trim().toLowerCase(Locale.ROOT),
                    line.substring(colon + 1).trim());
        }
        return headers;
    }

    private static String readBody(InputStream stream, Map<String, String> headers) throws IOException {
        if (headers.containsKey("transfer-encoding")) {
            throw new HttpException(HttpStatus.NOT_IMPLEMENTED, "send a body with Content-Length, not chunked");
        }
        String declared = headers.get("content-length");
        if (declared == null) {
            return "";
        }
        int length = parseLength(declared);
        if (length > MAX_BODY_BYTES) {
            throw new HttpException(HttpStatus.PAYLOAD_TOO_LARGE, "the body is longer than " + MAX_BODY_BYTES);
        }
        byte[] body = stream.readNBytes(length);
        if (body.length < length) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "the body was shorter than Content-Length said");
        }
        return new String(body, StandardCharsets.UTF_8);
    }

    private static int parseLength(String declared) {
        try {
            int length = Integer.parseInt(declared.trim());
            if (length < 0) {
                throw new HttpException(HttpStatus.BAD_REQUEST, "a negative Content-Length");
            }
            return length;
        } catch (NumberFormatException notANumber) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "Content-Length is not a number");
        }
    }

    private record RequestLine(String method, String path, Map<String, String> query) {}
}
