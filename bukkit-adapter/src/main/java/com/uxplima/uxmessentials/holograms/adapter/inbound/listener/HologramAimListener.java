package com.uxplima.uxmessentials.holograms.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import com.uxplima.uxmessentials.holograms.adapter.outbound.PacketHologramView;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class HologramAimListener implements Listener {

    @FunctionalInterface
    public interface Aim {
        Optional<PacketHologramView.Aimed> at(Player player, double reach);
    }

    private final Aim aim;
    private final PacketHologramView.ClickHandler onClick;
    private final double reach;

    public HologramAimListener(Aim aim, PacketHologramView.ClickHandler onClick, double reach) {
        this.aim = Objects.requireNonNull(aim, "aim");
        this.onClick = Objects.requireNonNull(onClick, "onClick");
        this.reach = reach;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (reach <= 0 || action == Action.PHYSICAL) {
            return;
        }
        Player player = event.getPlayer();
        Optional<PacketHologramView.Aimed> aimed = aim.at(player, reach);
        if (aimed.isEmpty()
                || blockInFront(player, event.getClickedBlock(), aimed.get().distance())) {
            return;
        }
        event.setUseItemInHand(Event.Result.DENY);
        event.setUseInteractedBlock(Event.Result.DENY);
        onClick.clicked(player, aimed.get().name(), action.isLeftClick());
    }

    private boolean blockInFront(Player player, @Nullable Block clicked, double hologram) {
        if (clicked == null) {
            return false;
        }
        Location eye = player.getEyeLocation();
        Vector from = eye.toVector();
        @Nullable RayTraceResult met = BoundingBox.of(clicked).rayTrace(from, eye.getDirection(), reach);
        return met != null && met.getHitPosition().distance(from) < hologram;
    }
}
