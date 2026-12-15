package com.uxplima.uxmessentials.vanish.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.VanishConfig;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.domain.VanishMessageKey;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VanishActionBar {

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final VanishStore store;
    private final VanishConfig config;

    public VanishActionBar(
            Server server, Scheduler scheduler, Messages messages, VanishStore store, VanishConfig config) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.store = Objects.requireNonNull(store, "store");
        this.config = Objects.requireNonNull(config, "config");
    }

    public void refresh() {
        if (!config.actionBar()) {
            return;
        }
        scheduler.onGlobal(() -> {
            for (UUID id : store.vanished()) {
                @Nullable Player player = server.getPlayer(id);
                if (player != null && player.isOnline()) {
                    PlayerRef who = BukkitRefs.toRef(player);
                    scheduler.onEntity(who, () -> send(who));
                }
            }
        });
    }

    public void show(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (!config.actionBar()) {
            return;
        }
        scheduler.onEntity(who, () -> send(who));
    }

    public void clear(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (!config.actionBar()) {
            return;
        }
        scheduler.onEntity(who, () -> {
            @Nullable Player player = server.getPlayer(who.uuid());
            if (player != null && player.isOnline()) {
                player.sendActionBar(Component.empty());
            }
        });
    }

    private void send(PlayerRef who) {
        @Nullable Player player = server.getPlayer(who.uuid());
        if (player == null || !player.isOnline()) {
            return;
        }
        Component line = StyledText.render(messages.resolve(who, VanishMessageKey.VANISH_ACTIONBAR, Map.of()));
        player.sendActionBar(line);
    }
}
