package com.uxplima.uxmessentials.security.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import io.papermc.paper.event.player.AsyncChatEvent;

import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
@SuppressWarnings("deprecation")
public final class PinEntryChatGuard implements Listener {

    private final Predicate<UUID> asking;
    private final Messages messages;
    private final MessageSink sink;

    public PinEntryChatGuard(Predicate<UUID> asking, Messages messages, MessageSink sink) {
        this.asking = Objects.requireNonNull(asking, "asking");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onLegacyChat(AsyncPlayerChatEvent event) {
        if (asking.test(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!asking.test(player.getUniqueId())) {
            return;
        }
        if (!event.isCancelled()) {
            PlayerRef ref = BukkitRefs.toRef(player);
            sink.deliver(ref, messages.resolve(ref, SecurityMessageKey.SECURITY_VERIFY_MUST_VERIFY, Map.of()));
        }
        event.setCancelled(true);
    }
}
