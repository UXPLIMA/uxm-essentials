package com.uxplima.uxmessentials.servertweaks.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import io.papermc.paper.event.player.AsyncChatEvent;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.servertweaks.application.SignedDirectiveQueue;
import com.uxplima.uxmessentials.servertweaks.domain.SignedChatDirective;
import com.uxplima.uxmessentials.servertweaks.domain.SignedSource;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SignedVelocityChatListener implements Listener {

    private final SignedDirectiveQueue queue;

    public SignedVelocityChatListener(SignedDirectiveQueue queue) {
        this.queue = Objects.requireNonNull(queue, "queue");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        queue.poll(event.getPlayer().getUniqueId(), SignedSource.CHAT).ifPresent(directive -> apply(event, directive));
    }

    private void apply(AsyncChatEvent event, SignedChatDirective directive) {
        if (directive.cancelled()) {
            event.setCancelled(true);
            return;
        }
        directive.modifiedMessage().ifPresent(message -> event.message(Component.text(message)));
    }
}
