package com.uxplima.uxmessentials.servertweaks.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import com.uxplima.uxmessentials.servertweaks.application.SignedDirectiveQueue;
import com.uxplima.uxmessentials.servertweaks.domain.SignedChatDirective;
import com.uxplima.uxmessentials.servertweaks.domain.SignedSource;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SignedVelocityCommandListener implements Listener {

    private final SignedDirectiveQueue queue;

    public SignedVelocityCommandListener(SignedDirectiveQueue queue) {
        this.queue = Objects.requireNonNull(queue, "queue");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        queue.poll(event.getPlayer().getUniqueId(), SignedSource.COMMAND)
                .ifPresent(directive -> apply(event, directive));
    }

    private void apply(PlayerCommandPreprocessEvent event, SignedChatDirective directive) {
        if (directive.cancelled()) {
            event.setCancelled(true);
            return;
        }
        directive.modifiedMessage().ifPresent(event::setMessage);
    }
}
