package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.holograms.domain.Visibility;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HologramViewers {

    private final Permissions permissions;
    private final Function<HologramName, Set<UUID>> manualViewers;
    private final Function<HologramName, Set<UUID>> blacklist;

    public HologramViewers(
            Permissions permissions,
            Function<HologramName, Set<UUID>> manualViewers,
            Function<HologramName, Set<UUID>> blacklist) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.manualViewers = Objects.requireNonNull(manualViewers, "manualViewers");
        this.blacklist = Objects.requireNonNull(blacklist, "blacklist");
    }

    boolean isBlacklisted(Hologram hologram, Player viewer) {
        return blacklist.apply(hologram.name()).contains(viewer.getUniqueId());
    }

    boolean maySee(Hologram hologram, Player viewer, Set<UUID> shown) {
        return maySee(permissions, hologram.visibility(), BukkitRefs.toRef(viewer), shown);
    }

    Set<UUID> shownViewersFor(Hologram hologram) {
        if (!hologram.visibility().isManual()) {
            return Set.of();
        }
        return manualViewers.apply(hologram.name());
    }

    static boolean maySee(Permissions permissions, Visibility visibility, PlayerRef who, Set<UUID> shownViewers) {
        if (visibility.isManual()) {
            return shownViewers.contains(who.uuid());
        }
        if (!visibility.isPermissionGated()) {
            return true;
        }
        String node = visibility.permission();
        return node != null && permissions.has(who, node);
    }
}
