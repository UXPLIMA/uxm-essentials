package com.uxplima.uxmessentials.servertweaks.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmessentials.servertweaks.application.SignedDirectiveQueue;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SignedVelocityQuitListener implements Listener {

    private final SignedDirectiveQueue queue;

    public SignedVelocityQuitListener(SignedDirectiveQueue queue) {
        this.queue = Objects.requireNonNull(queue, "queue");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        queue.forget(event.getPlayer().getUniqueId());
    }
}
