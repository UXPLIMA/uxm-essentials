package com.uxplima.uxmessentials.security.adapter;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;

import com.uxplima.uxmessentials.security.application.SecurityConfig;
import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VerificationFeedback {

    private static final Title.Times PROMPT_TIMES =
            Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(30), Duration.ofMillis(400));

    private static final Title.Times OUTCOME_TIMES =
            Title.Times.times(Duration.ofMillis(100), Duration.ofSeconds(2), Duration.ofMillis(400));

    private final SecurityConfig.Feedback config;
    private final Scheduler scheduler;
    private final Messages messages;
    private final Logger log;

    public VerificationFeedback(SecurityConfig.Feedback config, Scheduler scheduler, Messages messages, Logger log) {
        this.config = Objects.requireNonNull(config, "config");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void prompt(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        onViewer(viewer, player -> {
            showTitle(
                    player,
                    viewer,
                    SecurityMessageKey.SECURITY_VERIFY_TITLE,
                    SecurityMessageKey.SECURITY_VERIFY_SUBTITLE,
                    Map.of(),
                    PROMPT_TIMES);
            play(player, config.promptSound());
        });
    }

    public void keyPress(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        onViewer(viewer, player -> play(player, config.keySound()));
    }

    public void success(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        onViewer(viewer, player -> {
            showTitle(
                    player,
                    viewer,
                    SecurityMessageKey.SECURITY_VERIFY_SUCCESS_TITLE,
                    SecurityMessageKey.SECURITY_VERIFY_SUCCESS_SUBTITLE,
                    Map.of(),
                    OUTCOME_TIMES);
            play(player, config.successSound());
        });
    }

    public void failure(PlayerRef viewer, int remaining) {
        Objects.requireNonNull(viewer, "viewer");
        Map<String, String> placeholders = Map.of("remaining", Integer.toString(remaining));
        onViewer(viewer, player -> {
            showTitle(
                    player,
                    viewer,
                    SecurityMessageKey.SECURITY_VERIFY_FAILED_TITLE,
                    SecurityMessageKey.SECURITY_VERIFY_FAILED_SUBTITLE,
                    placeholders,
                    OUTCOME_TIMES);
            play(player, config.failureSound());
        });
    }

    private void showTitle(
            Player player,
            PlayerRef viewer,
            SecurityMessageKey title,
            SecurityMessageKey subtitle,
            Map<String, String> placeholders,
            Title.Times times) {
        if (!config.titles()) {
            return;
        }
        Component rendered = StyledText.render(messages.resolve(viewer, title, placeholders));
        Component renderedSub = StyledText.render(messages.resolve(viewer, subtitle, placeholders));
        player.showTitle(Title.title(rendered, renderedSub, times));
    }

    private void play(Player player, String key) {
        if (key.isBlank()) {
            return;
        }
        try {
            player.playSound(Sound.sound(Key.key(key), Sound.Source.MASTER, 1.0f, 1.0f));
        } catch (RuntimeException malformed) {
            log.warn("event=security_feedback_sound_invalid key={}", key);
        }
    }

    private void onViewer(PlayerRef viewer, Consumer<Player> body) {
        scheduler.onEntity(viewer, () -> {
            Player live = Bukkit.getPlayer(viewer.uuid());
            if (live != null && live.isOnline()) {
                body.accept(live);
            }
        });
    }
}
