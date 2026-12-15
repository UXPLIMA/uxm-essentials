package com.uxplima.uxmessentials.vanish.adapter.outbound;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.application.port.VanishView;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;
import com.uxplima.uxmessentials.vanish.domain.VanishLevels;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitVanishView implements VanishView {

    private static final String VANISHED = "vanished";

    private final Plugin plugin;
    private final Scheduler scheduler;
    private final VanishLevelResolver levels;

    public BukkitVanishView(Plugin plugin, Scheduler scheduler, VanishLevelResolver levels) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.levels = Objects.requireNonNull(levels, "levels");
    }

    @Override
    public void hide(PlayerRef who, VanishLevel level) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(level, "level");
        mark(who, true);
        forEachViewer((viewer, viewerRef) -> {
            if (viewerRef.equals(who)) {
                return;
            }
            @Nullable Player target = liveTarget(who);
            if (target == null) {
                return;
            }
            if (VanishLevels.sees(levels.seeLevel(viewerRef), level)) {
                viewer.showPlayer(plugin, target);
            } else {
                viewer.hidePlayer(plugin, target);
            }
        });
    }

    @Override
    public void reveal(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        mark(who, false);
        forEachViewer((viewer, viewerRef) -> {
            if (!viewerRef.equals(who)) {
                @Nullable Player target = liveTarget(who);
                if (target != null) {
                    viewer.showPlayer(plugin, target);
                }
            }
        });
    }

    private void forEachViewer(ViewerAction action) {
        scheduler.onGlobal(() -> {
            for (Player online : Bukkit.getOnlinePlayers()) {
                PlayerRef viewerRef = BukkitRefs.toRef(online);
                scheduler.onEntity(viewerRef, () -> {
                    @Nullable Player viewer = Bukkit.getPlayer(viewerRef.uuid());
                    if (viewer != null && viewer.isOnline()) {
                        action.run(viewer, viewerRef);
                    }
                });
            }
        });
    }

    @SuppressWarnings("deprecation")
    private void mark(PlayerRef who, boolean vanished) {
        scheduler.onEntity(who, () -> {
            @Nullable Player target = liveTarget(who);
            if (target == null) {
                return;
            }
            if (vanished) {
                target.setMetadata(VANISHED, new FixedMetadataValue(plugin, true));
            } else {
                target.removeMetadata(VANISHED, plugin);
            }
        });
    }

    private @Nullable Player liveTarget(PlayerRef who) {
        Player target = Bukkit.getPlayer(who.uuid());
        return target != null && target.isOnline() ? target : null;
    }

    @FunctionalInterface
    private interface ViewerAction {
        void run(Player viewer, PlayerRef viewerRef);
    }
}
