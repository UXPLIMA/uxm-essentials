package com.uxplima.uxmessentials.rest.socket;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class Frame {

    public static final int TEXT = 0x1;

    public static final int CLOSE = 0x8;

    public static final int PING = 0x9;

    public static final int PONG = 0xA;

    private static final int CONTINUATION = 0x0;

    static final int MAX_PAYLOAD_BYTES = 64 * 1024;

    public static final int CLOSE_GOING_AWAY = 1001;

    public static final int CLOSE_UNSUPPORTED = 1003;

    public static final int CLOSE_PROTOCOL_ERROR = 1002;

    public static final int CLOSE_TOO_BIG = 1009;

    private final int opcode;
    private final byte[] payload;

    Frame(int opcode, byte[] payload) {
        this.opcode = opcode;
        this.payload = Objects.requireNonNull(payload, "payload");
    }

    public int opcode() {
        return opcode;
    }

    public byte[] payload() {
        return payload;
    }

    public String text() {
        return new String(payload, StandardCharsets.UTF_8);
    }

    public static byte[] text(String message) {
        return frame(TEXT, message.getBytes(StandardCharsets.UTF_8));
    }

    public static byte[] pong(byte[] payload) {
        return frame(PONG, payload);
    }

    public static byte[] ping() {
        return frame(PING, new byte[0]);
    }

    public static byte[] close(int code, String reason) {
        byte[] words = reason.getBytes(StandardCharsets.UTF_8);
        byte[] payload = new byte[2 + words.length];
        payload[0] = (byte) (code >> 8);
        payload[1] = (byte) code;
        System.arraycopy(words, 0, payload, 2, words.length);
        return frame(CLOSE, payload);
    }

    public static Frame read(InputStream in) throws IOException {
        int first = next(in);
        boolean fin = (first & 0x80) != 0;
        int opcode = first & 0x0F;
        if (!fin || opcode == CONTINUATION) {
            throw new ProtocolException(CLOSE_UNSUPPORTED, "this listener does not read fragmented messages");
        }

        int second = next(in);
        if ((second & 0x80) == 0) {
            throw new ProtocolException(CLOSE_PROTOCOL_ERROR, "a frame from a client has to be masked");
        }
        long length = lengthOf(in, second & 0x7F);
        byte[] mask = in.readNBytes(4);
        if (mask.length < 4) {
            throw new EOFException("the connection ended inside a frame");
        }
        byte[] payload = in.readNBytes((int) length);
        if (payload.length < length) {
            throw new EOFException("the connection ended inside a frame");
        }
        for (int at = 0; at < payload.length; at++) {
            payload[at] = (byte) (payload[at] ^ mask[at % 4]);
        }
        return new Frame(opcode, payload);
    }

    private static long lengthOf(InputStream in, int declared) throws IOException {
        long length = declared;
        if (declared == 126) {
            length = ((long) next(in) << 8) | next(in);
        } else if (declared == 127) {
            length = 0;
            for (int at = 0; at < 8; at++) {
                length = (length << 8) | next(in);
            }
        }
        if (length < 0 || length > MAX_PAYLOAD_BYTES) {
            throw new ProtocolException(CLOSE_TOO_BIG, "a frame longer than " + MAX_PAYLOAD_BYTES + " bytes");
        }
        return length;
    }

    private static int next(InputStream in) throws IOException {
        int read = in.read();
        if (read < 0) {
            throw new EOFException("the connection ended between frames");
        }
        return read;
    }

    private static byte[] frame(int opcode, byte[] payload) {
        byte[] header = headerFor(opcode, payload.length);
        byte[] whole = new byte[header.length + payload.length];
        System.arraycopy(header, 0, whole, 0, header.length);
        System.arraycopy(payload, 0, whole, header.length, payload.length);
        return whole;
    }

    private static byte[] headerFor(int opcode, int length) {
        byte first = (byte) (0x80 | opcode);
        if (length < 126) {
            return new byte[] {first, (byte) length};
        }
        if (length < 0x1_0000) {
            return new byte[] {first, 126, (byte) (length >> 8), (byte) length};
        }
        return new byte[] {
            first, 127, 0, 0, 0, 0, (byte) (length >> 24), (byte) (length >> 16), (byte) (length >> 8), (byte) length
        };
    }

    public static final class ProtocolException extends IOException {

        private static final long serialVersionUID = 1L;

        private final int closeCode;

        ProtocolException(int closeCode, String message) {
            super(message);
            this.closeCode = closeCode;
        }

        public int closeCode() {
            return closeCode;
        }
    }
}
