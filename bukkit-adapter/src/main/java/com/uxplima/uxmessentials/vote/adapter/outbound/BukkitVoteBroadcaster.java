package com.uxplima.uxmessentials.vote.adapter.outbound;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.bukkit.Sound;
import org.bukkit.entity.Player;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ChannelBroadcaster;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ChannelDisplay;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.vote.application.port.BroadcastVisibility;
import com.uxplima.uxmessentials.vote.application.port.VoteBroadcaster;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitVoteBroadcaster implements VoteBroadcaster {

    private static final MessageKey PREFIX = () -> "prefix";

    private final Messages messages;
    private final BroadcastVisibility visibility;
    private final ChannelBroadcaster channels;
    private final @Nullable Sound sound;

    public BukkitVoteBroadcaster(
            Scheduler scheduler, Messages messages, BroadcastVisibility visibility, BroadcastDisplay display) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(display, "display");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.visibility = Objects.requireNonNull(visibility, "visibility");
        this.channels = new ChannelBroadcaster(scheduler, display.toChannelDisplay());
        this.sound = display.sound();
    }

    @Override
    public void broadcast(MessageKey key, Map<String, String> placeholders, Set<BroadcastChannel> targets) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        Objects.requireNonNull(targets, "channels");
        if (targets.isEmpty()) {
            return;
        }
        Map<String, String> safePlaceholders = Map.copyOf(placeholders);
        channels.broadcast(player -> render(player, key, safePlaceholders), targets, sound);
    }

    private @Nullable Component render(Player player, MessageKey key, Map<String, String> placeholders) {
        PlayerRef who = new PlayerRef(player.getUniqueId(), player.getName());
        if (!visibility.receivesBroadcasts(who)) {
            return null;
        }
        String rendered = messages.resolve(who, key, placeholders);
        TagResolver prefix = Placeholder.parsed("prefix", messages.resolve(who, PREFIX, Map.of()));
        return StyledText.render(rendered, prefix);
    }

    public record BroadcastDisplay(
            int titleFadeInMs,
            int titleStayMs,
            int titleFadeOutMs,
            BossBar.Color bossBarColor,
            BossBar.Overlay bossBarOverlay,
            long bossBarSeconds,
            @Nullable Sound sound) {

        public BroadcastDisplay {
            Objects.requireNonNull(bossBarColor, "bossBarColor");
            Objects.requireNonNull(bossBarOverlay, "bossBarOverlay");
            if (bossBarSeconds < 1) {
                bossBarSeconds = 1;
            }
        }

        public ChannelDisplay toChannelDisplay() {
            return new ChannelDisplay(
                    titleFadeInMs, titleStayMs, titleFadeOutMs, bossBarColor, bossBarOverlay, bossBarSeconds);
        }

        public static BossBar.Color color(String name) {
            try {
                return BossBar.Color.valueOf(name.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException unknown) {
                return BossBar.Color.PURPLE;
            }
        }

        public static BossBar.Overlay overlay(String name) {
            try {
                return BossBar.Overlay.valueOf(name.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException unknown) {
                return BossBar.Overlay.PROGRESS;
            }
        }
    }
}
