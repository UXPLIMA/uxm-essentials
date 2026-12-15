package com.uxplima.uxmessentials.servertweaks.domain;

import java.io.ByteArrayInputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;
import java.util.UUID;

public record SignedVelocityFrame(UUID player, SignedSource source, SignedChatDirective directive) {

    private static final String RESULT_ALLOWED = "ALLOWED";
    private static final String RESULT_CANCEL = "CANCEL";
    private static final String RESULT_MODIFY = "MODIFY";

    public SignedVelocityFrame {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(directive, "directive");
    }

    public static SignedVelocityFrame decode(byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            UUID player = UUID.fromString(in.readUTF());
            SignedSource source = SignedSource.fromWire(in.readUTF());
            return new SignedVelocityFrame(player, source, directiveFrom(in, in.readUTF()));
        } catch (IOException ioFailure) {
            throw new UncheckedIOException("truncated SignedVelocity frame", ioFailure);
        }
    }

    private static SignedChatDirective directiveFrom(DataInput in, String result) throws IOException {
        return switch (result) {
            case RESULT_ALLOWED -> SignedChatDirective.allow();
            case RESULT_CANCEL -> SignedChatDirective.cancel();
            case RESULT_MODIFY -> SignedChatDirective.modify(in.readUTF());
            default -> throw new IllegalArgumentException("unknown SignedVelocity result: " + result);
        };
    }
}
