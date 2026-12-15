package com.uxplima.uxmessentials.communication.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import com.uxplima.uxmessentials.communication.application.port.BroadcastOptOutStore;
import com.uxplima.uxmessentials.communication.domain.Announcement;
import com.uxplima.uxmessentials.communication.domain.CommunicationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRegistryKeys;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ChannelBroadcaster;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.ChatCentre;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.display.ConditionContext;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.text.CenteredTextPadder;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitAnnouncerBroadcaster {

    private final MessageSink sink;
    private final Messages messages;
    private final BroadcastOptOutStore optOut;
    private final ChannelBroadcaster channels;
    private final Function<Player, ConditionContext> conditionContext;
    private final Scheduler scheduler;
    private final Consumer<String> elsewhere;

    public BukkitAnnouncerBroadcaster(
            MessageSink sink,
            Messages messages,
            BroadcastOptOutStore optOut,
            ChannelBroadcaster channels,
            Function<Player, ConditionContext> conditionContext,
            Scheduler scheduler,
            Consumer<String> elsewhere) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.optOut = Objects.requireNonNull(optOut, "optOut");
        this.channels = Objects.requireNonNull(channels, "channels");
        this.conditionContext = Objects.requireNonNull(conditionContext, "conditionContext");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.elsewhere = Objects.requireNonNull(elsewhere, "elsewhere");
    }

    public void broadcast(Announcement announcement) {
        Objects.requireNonNull(announcement, "announcement");
        @Nullable Sound sound = announcement.sound().map(BukkitRegistryKeys::resolveSound).orElse(null);
        channels.broadcast(player -> render(announcement, player), announcement.channels(), sound);
    }

    public void preview(Announcement announcement, Player viewer) {
        Objects.requireNonNull(announcement, "announcement");
        Objects.requireNonNull(viewer, "viewer");
        @Nullable Sound sound = announcement.sound().map(BukkitRegistryKeys::resolveSound).orElse(null);
        Component component = renderLines(announcement, viewer.getUniqueId());
        channels.deliverOne(BukkitRefs.toRef(viewer), component, announcement.channels(), sound);
    }

    private @Nullable Component render(Announcement announcement, Player player) {
        PlayerRef who = BukkitRefs.toRef(player);
        if (!optOut.receivesBroadcasts(who)) {
            return null;
        }
        if (!announcement.condition().matches(conditionContext.apply(player))) {
            return null;
        }
        return renderLines(announcement, player.getUniqueId());
    }

    private static Component renderLines(Announcement announcement, UUID viewer) {
        return Component.join(
                JoinConfiguration.newlines(),
                announcement.lines().stream()
                        .map(line -> renderLine(announcement.centered(), line, viewer))
                        .toList());
    }

    private static Component renderLine(boolean centred, String line, UUID viewer) {
        Optional<String> marked = ChatCentre.afterMarker(line);
        Component drawn = HudText.render(viewer, marked.orElse(line));
        return centred || marked.isPresent() ? CenteredTextPadder.centred(drawn) : drawn;
    }

    public void broadcast(String body) {
        Objects.requireNonNull(body, "body");
        broadcastHere(body);
        elsewhere.accept(body);
    }

    public void broadcastHere(String body) {
        Objects.requireNonNull(body, "body");
        scheduler.onGlobal(() -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                PlayerRef who = BukkitRefs.toRef(player);
                if (optOut.receivesBroadcasts(who)) {
                    sink.deliver(who, framed(who, body));
                }
            }
        });
    }

    public void broadcastToWorld(String body, UUID worldId) {
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(worldId, "worldId");
        scheduler.onGlobal(() -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.getWorld().getUID().equals(worldId)) {
                    continue;
                }
                PlayerRef who = BukkitRefs.toRef(player);
                if (optOut.receivesBroadcasts(who)) {
                    sink.deliver(who, framed(who, body));
                }
            }
        });
    }

    private String framed(PlayerRef viewer, String body) {
        return messages.resolveAsWritten(viewer, CommunicationMessageKey.BROADCAST_LINE, Map.of("message", body));
    }

    public void withOnlineCount(java.util.function.IntConsumer consumer) {
        Objects.requireNonNull(consumer, "consumer");
        scheduler.onGlobal(() -> consumer.accept(Bukkit.getOnlinePlayers().size()));
    }
}
