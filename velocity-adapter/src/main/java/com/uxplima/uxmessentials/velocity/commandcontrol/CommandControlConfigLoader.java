package com.uxplima.uxmessentials.velocity.commandcontrol;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class CommandControlConfigLoader {

    private static final String FILE_NAME = "config.conf";
    private static final String RESOURCE = "/config.conf";

    private CommandControlConfigLoader() {}

    public static ConfigurationNode load(Path dataDirectory) throws ConfigurateException {
        Objects.requireNonNull(dataDirectory, "dataDirectory");
        Path file = dataDirectory.resolve(FILE_NAME);
        extractDefaultIfMissing(file);
        return HoconConfigurationLoader.builder().path(file).build().load();
    }

    private static void extractDefaultIfMissing(Path file) {
        if (Files.exists(file)) {
            return;
        }
        try (InputStream resource = CommandControlConfigLoader.class.getResourceAsStream(RESOURCE)) {
            Files.createDirectories(Objects.requireNonNull(file.getParent(), "parent"));
            if (resource == null) {
                return;
            }
            Files.copy(resource, file);
        } catch (IOException failure) {
            throw new UncheckedExtractException("failed to extract default " + FILE_NAME, failure);
        }
    }

    public static final class UncheckedExtractException extends RuntimeException {
        UncheckedExtractException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
