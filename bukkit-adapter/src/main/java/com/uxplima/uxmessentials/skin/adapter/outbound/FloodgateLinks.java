package com.uxplima.uxmessentials.skin.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.Server;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.player.FloodgatePlayer;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FloodgateLinks {

    private static final String FLOODGATE = "floodgate";

    private FloodgateLinks() {}

    public static Function<UUID, Optional<PlayerRef>> of(Server server) {
        Objects.requireNonNull(server, "server");
        return player -> server.getPluginManager().isPluginEnabled(FLOODGATE) ? Api.linked(player) : Optional.empty();
    }

    private static final class Api {

        private Api() {}

        static Optional<PlayerRef> linked(UUID player) {
            FloodgatePlayer bedrock = FloodgateApi.getInstance().getPlayer(player);
            if (bedrock == null || !bedrock.isLinked()) {
                return Optional.empty();
            }
            return Optional.of(new PlayerRef(bedrock.getJavaUniqueId(), bedrock.getJavaUsername()));
        }
    }
}
