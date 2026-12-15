package com.uxplima.uxmessentials.shared.adapter.inbound.networkpresence;

import java.util.Objects;

import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.application.networkpresence.TrackNetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.event.user.UserDataRecalculateEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LuckPermsPresenceTraits {

    private LuckPermsPresenceTraits() {}

    public static void watch(Plugin plugin, Scheduler scheduler, TrackNetworkPresence track) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(track, "track");
        var unused = LuckPermsProvider.get().getEventBus().subscribe(plugin, UserDataRecalculateEvent.class, event -> {
            PlayerRef who = new PlayerRef(
                    event.getUser().getUniqueId(),
                    Objects.requireNonNullElse(event.getUser().getUsername(), "?"));
            scheduler.onEntity(who, () -> track.retrait(who.uuid()));
        });
    }
}
