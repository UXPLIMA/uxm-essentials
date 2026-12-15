package com.uxplima.uxmessentials.moderation.adapter.outbound;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmessentials.moderation.application.SanctionReasons;
import com.uxplima.uxmessentials.moderation.application.port.SanctionBroadcast;
import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PermissionSanctionBroadcast implements SanctionBroadcast {

    private static final String RECEIVE_NODE = EnforcementPermissions.MODERATION_BROADCAST_RECEIVE;

    private static final PlayerRef CONSOLE = PlayerRef.system("console");

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final MessageSink sink;
    private final String prefixTemplate;

    public PermissionSanctionBroadcast(
            Server server, Scheduler scheduler, Messages messages, MessageSink sink, String prefixTemplate) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.prefixTemplate = Objects.requireNonNull(prefixTemplate, "prefixTemplate");
    }

    @Override
    public void announce(MessageKey key, Map<String, String> placeholders) {
        announce(key, placeholders, Optional.empty());
    }

    @Override
    public void announce(MessageKey key, Map<String, String> placeholders, Optional<DrawnReason> drawn) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        Objects.requireNonNull(drawn, "drawn");
        Map<String, String> safe = Map.copyOf(placeholders);
        scheduler.onGlobal(() -> fanOut(key, safe, drawn));
    }

    private void fanOut(MessageKey key, Map<String, String> placeholders, Optional<DrawnReason> drawn) {
        for (Player player : server.getOnlinePlayers()) {
            if (player.hasPermission(RECEIVE_NODE)) {
                PlayerRef who = new PlayerRef(player.getUniqueId(), player.getName());
                sink.deliver(who, messages.resolve(who, key, readBy(who, placeholders, drawn)));
            }
        }
        sendToConsole(key, placeholders, drawn);
    }

    private Map<String, String> readBy(
            PlayerRef reader, Map<String, String> placeholders, Optional<DrawnReason> drawn) {
        boolean noReason = drawn.isEmpty()
                && placeholders.containsKey("reason")
                && placeholders.getOrDefault("reason", "").isBlank();
        if (!placeholders.containsValue(PERMANENT) && drawn.isEmpty() && !noReason) {
            return placeholders;
        }
        Map<String, String> read = new HashMap<>(placeholders);
        if (placeholders.containsValue(PERMANENT)) {
            String word = messages.fragment(reader, ModerationMessageKey.MOD_GUI_VALUE_PERMANENT, Map.of());
            read.replaceAll((name, value) -> PERMANENT.equals(value) ? word : value);
        }
        if (noReason) {
            read.put("reason", SanctionReasons.none(messages, reader));
        }
        drawn.ifPresent(reason ->
                read.put("reason", SanctionReasons.shown(messages, reader, Optional.empty(), Optional.of(reason))));
        return read;
    }

    private void sendToConsole(MessageKey key, Map<String, String> placeholders, Optional<DrawnReason> drawn) {
        TagResolver prefix = Placeholder.parsed("prefix", prefixTemplate);
        String rendered = messages.resolve(CONSOLE, key, readBy(CONSOLE, placeholders, drawn));
        server.getConsoleSender().sendMessage(StyledText.render(rendered, prefix));
    }
}
