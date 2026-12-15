package com.uxplima.uxmessentials.moderation.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import com.uxplima.uxmessentials.moderation.application.port.CommandSpyStore;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandSpyListener implements Listener {

    private final CommandSpyStore store;
    private final Messages messages;
    private final MessageSink sink;

    public CommandSpyListener(CommandSpyStore store, Messages messages, MessageSink sink) {
        this.store = Objects.requireNonNull(store, "store");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        var spies = store.activeSpies();
        if (spies.isEmpty()) {
            return;
        }
        Player runner = event.getPlayer();
        PlayerRef runnerRef = BukkitRefs.toRef(runner);
        Map<String, String> placeholders = Map.of(
                "player", runner.getName(),
                "command", event.getMessage());
        for (PlayerRef spy : spies) {
            if (!spy.uuid().equals(runnerRef.uuid())) {
                sink.deliver(spy, messages.resolve(spy, ModerationMessageKey.COMMANDSPY_OBSERVED, placeholders));
            }
        }
    }
}
