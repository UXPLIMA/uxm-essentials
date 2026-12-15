package com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmlib.pipeline.PacketPipeline;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ChannelHideConnectionListener implements Listener {

    private final PacketPipeline pipeline;
    private final String bypassPermission;

    public ChannelHideConnectionListener(PacketPipeline pipeline, String bypassPermission) {
        this.pipeline = Objects.requireNonNull(pipeline, "pipeline");
        if (bypassPermission == null || bypassPermission.isBlank()) {
            throw new IllegalArgumentException("bypassPermission must be non-blank");
        }
        this.bypassPermission = bypassPermission;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission(bypassPermission)) {
            pipeline.inject(player);
        }
    }
}
