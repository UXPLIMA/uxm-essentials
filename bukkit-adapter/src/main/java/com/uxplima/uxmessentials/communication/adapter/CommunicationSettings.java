package com.uxplima.uxmessentials.communication.adapter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.communication.application.InfoRegistry;
import com.uxplima.uxmessentials.communication.domain.AdvancementNoticeConfig;
import com.uxplima.uxmessentials.communication.domain.AnnouncerConfig;
import com.uxplima.uxmessentials.communication.domain.ChatFormatPolicy;
import com.uxplima.uxmessentials.communication.domain.DeathCausePolicies;
import com.uxplima.uxmessentials.communication.domain.InfoPage;
import com.uxplima.uxmessentials.communication.domain.JoinGroupPolicies;
import com.uxplima.uxmessentials.communication.domain.MessagePolicy;
import com.uxplima.uxmessentials.communication.domain.ServerSwitchPolicy;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ChannelDisplay;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

@NullMarked
public final class CommunicationSettings {

    private static final List<String> CONTENT_FILES =
            List.of("join-quit.conf", "announcer.conf", "advancements.conf", "info-pages.conf", "chat.conf");

    private static final String MOTD_PAGE = "motd";

    private final Path moduleDir;
    private final Logger log;
    private final AtomicReference<CommunicationContent> content;

    public CommunicationSettings(Path moduleDir, Logger log) {
        this.moduleDir = Objects.requireNonNull(moduleDir, "moduleDir");
        this.log = Objects.requireNonNull(log, "log");
        this.content = new AtomicReference<>(CommunicationContentCodec.read(mergedContent(moduleDir, log, false)));
    }

    public JoinGroupPolicies joinPolicies() {
        return current().join();
    }

    public MessagePolicy joinPolicy() {
        return current().join().defaultPolicy();
    }

    public MessagePolicy firstJoinPolicy() {
        return current().firstJoin();
    }

    public List<String> motdLines() {
        return current().motd();
    }

    public MessagePolicy quitPolicy() {
        return current().quit();
    }

    public MessagePolicy deathPolicy() {
        return current().death().defaultPolicy();
    }

    public DeathCausePolicies deathCausePolicies() {
        return current().death();
    }

    public AnnouncerConfig announcerConfig() {
        return current().announcer();
    }

    public ChannelDisplay announcerDisplay() {
        return current().announcerDisplay();
    }

    public AdvancementNoticeConfig advancementNotices() {
        return current().advancements();
    }

    public ChatFormatPolicy chatFormatPolicy() {
        return current().chat();
    }

    public ServerSwitchPolicy serverSwitches() {
        return current().switches();
    }

    public Optional<String> deathInfoPage() {
        return current().deathInfoPage();
    }

    public boolean motdOnJoin() {
        return current().motdOnJoin();
    }

    public Optional<InfoPage> motdPage() {
        return InfoRegistry.of(current().infoPages()).find(MOTD_PAGE);
    }

    public InfoRegistry infoRegistry() {
        return InfoRegistry.of(current().infoPages());
    }

    public void reload() {
        content.set(CommunicationContentCodec.read(mergedContent(moduleDir, log, true)));
    }

    private CommunicationContent current() {
        return Objects.requireNonNull(content.get(), "content");
    }

    private static ConfigurationNode mergedContent(Path moduleDir, Logger log, boolean failOnReadError) {
        ConfigurationNode merged = CommentedConfigurationNode.root();
        for (String name : CONTENT_FILES) {
            mergeFile(merged, moduleDir.resolve(name), log, failOnReadError);
        }
        return merged;
    }

    private static void mergeFile(ConfigurationNode target, Path file, Logger log, boolean failOnReadError) {
        if (!Files.exists(file)) {
            return;
        }
        try {
            target.mergeFrom(
                    HoconConfigurationLoader.builder().path(file).build().load());
        } catch (ConfigurateException failure) {
            log.error("failed to load " + file + "; communication runs inert", failure);
            if (failOnReadError) {
                throw new IllegalStateException("failed to parse communication config " + file, failure);
            }
        }
    }
}
