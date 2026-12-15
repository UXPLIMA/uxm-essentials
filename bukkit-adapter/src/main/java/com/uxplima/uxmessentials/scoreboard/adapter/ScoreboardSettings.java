package com.uxplima.uxmessentials.scoreboard.adapter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.scoreboard.domain.SidebarConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationDef;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

@NullMarked
public final class ScoreboardSettings {

    private static final String CONTENT_FILE = "config.conf";

    private final Path moduleDir;
    private final Logger log;
    private final AtomicReference<ScoreboardContentCodec.Parsed> parsed;

    public ScoreboardSettings(Path moduleDir, Logger log) {
        this.moduleDir = Objects.requireNonNull(moduleDir, "moduleDir");
        this.log = Objects.requireNonNull(log, "log");
        this.parsed = new AtomicReference<>(ScoreboardContentCodec.read(load(moduleDir, log, false), log));
    }

    public SidebarConfig boards() {
        return Objects.requireNonNull(parsed.get(), "parsed").boards();
    }

    public List<AnimationDef> animations() {
        return Objects.requireNonNull(parsed.get(), "parsed").animations();
    }

    public Duration refreshInterval() {
        return Objects.requireNonNull(parsed.get(), "parsed").refreshInterval();
    }

    public void reload() {
        parsed.set(ScoreboardContentCodec.read(load(moduleDir, log, true), log));
    }

    private static ConfigurationNode load(Path moduleDir, Logger log, boolean failOnReadError) {
        Path file = moduleDir.resolve(CONTENT_FILE);
        if (!Files.exists(file)) {
            return CommentedConfigurationNode.root();
        }
        try {
            return HoconConfigurationLoader.builder().path(file).build().load();
        } catch (ConfigurateException failure) {
            log.error("failed to load " + file + "; scoreboard runs inert", failure);
            if (failOnReadError) {
                throw new IllegalStateException("failed to parse scoreboard config " + file, failure);
            }
            return CommentedConfigurationNode.root();
        }
    }
}
