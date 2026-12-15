package com.uxplima.uxmessentials.nametags.adapter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.nametags.domain.NametagConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationDef;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

@NullMarked
public final class NametagSettings {

    private static final String CONTENT_FILE = "config.conf";

    private final Path moduleDir;
    private final Logger log;
    private final AtomicReference<NametagContentCodec.Parsed> parsed;

    public NametagSettings(Path moduleDir, Logger log) {
        this.moduleDir = Objects.requireNonNull(moduleDir, "moduleDir");
        this.log = Objects.requireNonNull(log, "log");
        this.parsed = new AtomicReference<>(NametagContentCodec.read(load(moduleDir, log, false), log));
    }

    public NametagConfig formats() {
        return Objects.requireNonNull(parsed.get(), "parsed").formats();
    }

    public List<AnimationDef> animations() {
        return Objects.requireNonNull(parsed.get(), "parsed").animations();
    }

    public Duration refreshInterval() {
        return Objects.requireNonNull(parsed.get(), "parsed").refreshInterval();
    }

    public boolean hideVanillaName() {
        return Objects.requireNonNull(parsed.get(), "parsed").hideVanillaName();
    }

    public void reload() {
        parsed.set(NametagContentCodec.read(load(moduleDir, log, true), log));
    }

    private static ConfigurationNode load(Path moduleDir, Logger log, boolean failOnReadError) {
        Path file = moduleDir.resolve(CONTENT_FILE);
        if (!Files.exists(file)) {
            return CommentedConfigurationNode.root();
        }
        try {
            return HoconConfigurationLoader.builder().path(file).build().load();
        } catch (ConfigurateException failure) {
            log.error("failed to load " + file + "; nametags runs inert", failure);
            if (failOnReadError) {
                throw new IllegalStateException("failed to parse nametags config " + file, failure);
            }
            return CommentedConfigurationNode.root();
        }
    }
}
