package com.uxplima.uxmessentials.presence.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.presence.application.PlayerNicks;
import com.uxplima.uxmessentials.presence.domain.NickState;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NickJoinListener implements Listener {

    private final PlayerNicks nicks;
    private final Scheduler scheduler;
    private final Logger log;
    private final NamespacedKey legacyKey;

    public NickJoinListener(Plugin plugin, PlayerNicks nicks, Scheduler scheduler, Logger log) {
        this.legacyKey = new NamespacedKey(Objects.requireNonNull(plugin, "plugin"), "display-nick");
        this.nicks = Objects.requireNonNull(nicks, "nicks");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        nicks.joined(player.getUniqueId());
        takeOverLegacy(player);
    }

    private void takeOverLegacy(Player player) {
        String legacy = player.getPersistentDataContainer().get(legacyKey, PersistentDataType.STRING);
        if (legacy == null) {
            return;
        }
        NickState stored = nicks.stored(player.getUniqueId()).orElse(null);
        if (stored == null) {
            return;
        }
        PlayerRef ref = BukkitRefs.toRef(player);
        if (stored.version() != 0L) {
            removeLegacy(ref);
            return;
        }
        scheduler.async(() -> {
            try {
                if (nicks.adoptLegacy(ref.uuid(), ref.name(), legacy)) {
                    removeLegacy(ref);
                }
            } catch (RuntimeException unreachable) {
                log.warn(
                        "event=legacy_nick_kept player={} reason={}; taken over at the next join",
                        ref.name(),
                        String.valueOf(unreachable.getMessage()));
            }
        });
    }

    private void removeLegacy(PlayerRef ref) {
        scheduler.onEntity(ref, () -> {
            Player here = org.bukkit.Bukkit.getPlayer(ref.uuid());
            if (here != null) {
                here.getPersistentDataContainer().remove(legacyKey);
            }
        });
    }
}
