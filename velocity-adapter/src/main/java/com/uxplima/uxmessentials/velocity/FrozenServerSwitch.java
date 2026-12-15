package com.uxplima.uxmessentials.velocity;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import com.uxplima.uxmessentials.velocity.commandcontrol.ProxyCatalog;
import com.uxplima.uxmessentials.velocity.commandcontrol.ProxyCommandMessages;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class FrozenServerSwitch {

    private static final String BLOCKED = "proxy.freeze.switch-blocked";

    private final ProxyFreezes freezes;
    private final Function<String, Optional<RegisteredServer>> servers;
    private final ProxyCatalog catalog;

    FrozenServerSwitch(
            ProxyFreezes freezes, Function<String, Optional<RegisteredServer>> servers, ProxyCatalog catalog) {
        this.freezes = Objects.requireNonNull(freezes, "freezes");
        this.servers = Objects.requireNonNull(servers, "servers");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    @Subscribe
    public void onServerPreConnect(ServerPreConnectEvent event) {
        Player player = event.getPlayer();
        Optional<RegisteredServer> target = event.getResult().getServer();
        if (target.isEmpty()) {
            return;
        }
        Decision decision = decide(
                freezes.frozenOn(player.getUniqueId()),
                target.get().getServerInfo().getName(),
                player.getCurrentServer().isPresent());
        switch (decision) {
            case Decision.Allow allow -> {}
            case Decision.Refuse refuse -> {
                event.setResult(ServerPreConnectEvent.ServerResult.denied());
                String line = catalog.line(player.getEffectiveLocale(), BLOCKED);
                if (!line.isBlank()) {
                    player.sendMessage(ProxyCommandMessages.styled(line));
                }
            }
            case Decision.SendTo sendTo ->
                servers.apply(sendTo.server())
                        .ifPresent(server -> event.setResult(ServerPreConnectEvent.ServerResult.allowed(server)));
        }
    }

    static Decision decide(Optional<String> frozenOn, String target, boolean switching) {
        if (frozenOn.isEmpty() || frozenOn.get().equals(target)) {
            return new Decision.Allow();
        }
        return switching ? new Decision.Refuse() : new Decision.SendTo(frozenOn.get());
    }

    sealed interface Decision {

        record Allow() implements Decision {}

        record Refuse() implements Decision {}

        record SendTo(String server) implements Decision {}
    }
}
