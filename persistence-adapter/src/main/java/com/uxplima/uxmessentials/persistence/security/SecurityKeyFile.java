package com.uxplima.uxmessentials.persistence.security;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;
import java.util.Set;

public final class SecurityKeyFile {

    private static final int KEY_BYTES = 32;

    private SecurityKeyFile() {}

    public static byte[] loadOrCreate(Path keyFile) {
        Objects.requireNonNull(keyFile, "keyFile");
        try {
            if (Files.exists(keyFile)) {
                return readExisting(keyFile);
            }
            return createNew(keyFile);
        } catch (IOException failure) {
            throw new IllegalStateException("could not load or create the security key-file at " + keyFile, failure);
        }
    }

    private static byte[] readExisting(Path keyFile) throws IOException {
        byte[] key = Base64.getDecoder()
                .decode(Files.readString(keyFile, StandardCharsets.UTF_8).trim());
        if (key.length != 16 && key.length != 24 && key.length != 32) {
            throw new IllegalStateException("security key-file holds an invalid AES key length: " + key.length);
        }
        return key;
    }

    private static byte[] createNew(Path keyFile) throws IOException {
        byte[] key = new byte[KEY_BYTES];
        new SecureRandom().nextBytes(key);
        Path parent = keyFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        byte[] encoded = Base64.getEncoder().encodeToString(key).getBytes(StandardCharsets.UTF_8);
        try (SeekableByteChannel channel = Files.newByteChannel(keyFile, createOptions(), ownerOnly(keyFile))) {
            channel.write(ByteBuffer.wrap(encoded));
        }
        return key;
    }

    private static Set<OpenOption> createOptions() {
        return Set.of(StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
    }

    private static FileAttribute<?>[] ownerOnly(Path keyFile) {
        boolean posix = keyFile.getFileSystem().supportedFileAttributeViews().contains("posix");
        if (!posix) {
            return new FileAttribute<?>[0];
        }
        return new FileAttribute<?>[] {
            PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))
        };
    }
}
