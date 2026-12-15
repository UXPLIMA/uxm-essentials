package com.uxplima.uxmessentials.shared.adapter.outbound.serverlinks;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

@NullMarked
public final class ServerLinksConfig {

    private static final String FILE = "config.conf";
    private static final String SERVER_LINKS = "server-links";

    private final Path dataFolder;
    private final Logger log;

    public ServerLinksConfig(Path dataFolder, Logger log) {
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.log = Objects.requireNonNull(log, "log");
    }

    public List<RawLink> read() {
        ConfigurationNode root = load();
        ConfigurationNode links = root.node(SERVER_LINKS);
        if (links.virtual() || !links.isList()) {
            return List.of();
        }
        List<RawLink> raw = new ArrayList<>();
        for (ConfigurationNode entry : links.childrenList()) {
            raw.add(new RawLink(
                    entry.node("type").getString(),
                    entry.node("label").getString(),
                    entry.node("url").getString()));
        }
        return List.copyOf(raw);
    }

    private ConfigurationNode load() {
        Path file = dataFolder.resolve(FILE);
        if (!Files.exists(file)) {
            return CommentedConfigurationNode.root();
        }
        try {
            return HoconConfigurationLoader.builder().path(file).build().load();
        } catch (ConfigurateException failure) {
            log.error("failed to read server-links from " + file, failure);
            return CommentedConfigurationNode.root();
        }
    }

    public record RawLink(
            @Nullable String type,
            @Nullable String label,
            @Nullable String url) {}
}
