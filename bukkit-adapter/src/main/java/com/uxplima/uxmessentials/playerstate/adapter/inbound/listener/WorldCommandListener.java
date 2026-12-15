package com.uxplima.uxmessentials.playerstate.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import com.uxplima.uxmessentials.playerstate.application.WorldCommandPolicy;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldCommandListener implements Listener {

    public static final String BYPASS_NODE = PlayerstatePermissions.WORLD_COMMAND_BYPASS;

    private final WorldCommandPolicy policy;
    private final Messages messages;
    private final MessageSink sink;

    public WorldCommandListener(WorldCommandPolicy policy, Messages messages, MessageSink sink) {
        this.policy = Objects.requireNonNull(policy, "policy");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (policy.isEmpty()) {
            return;
        }
        Player player = event.getPlayer();
        if (player.hasPermission(BYPASS_NODE)) {
            return;
        }
        if (!policy.isBlocked(player.getWorld().getName(), label(event.getMessage()))) {
            return;
        }
        event.setCancelled(true);
        PlayerRef who = BukkitRefs.toRef(player);
        sink.deliver(who, messages.resolve(who, PlayerstateMessageKey.WORLD_COMMAND_BLOCKED, Map.of()));
    }

    private static String label(String rawMessage) {
        String body = rawMessage.startsWith("/") ? rawMessage.substring(1) : rawMessage;
        int space = body.indexOf(' ');
        return space < 0 ? body : body.substring(0, space);
    }
}
