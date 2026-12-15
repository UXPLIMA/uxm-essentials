package com.uxplima.uxmessentials.shared.adapter.outbound.lookup;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToIntFunction;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.networkpresence.NetworkPlayers;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VisibleNetwork {

    public static final VisibleNetwork NONE = new VisibleNetwork(null, player -> 0);

    private final @Nullable NetworkPlayers players;
    private final ToIntFunction<PlayerRef> seeLevel;

    private VisibleNetwork(@Nullable NetworkPlayers players, ToIntFunction<PlayerRef> seeLevel) {
        this.players = players;
        this.seeLevel = Objects.requireNonNull(seeLevel, "seeLevel");
    }

    public static VisibleNetwork of(NetworkPlayers players, ToIntFunction<PlayerRef> seeLevel) {
        return new VisibleNetwork(Objects.requireNonNull(players, "players"), seeLevel);
    }

    public List<OnlinePlayer> elsewhere(@Nullable CommandSender viewer) {
        return players == null ? List.of() : players.elsewhere(levelOf(viewer));
    }

    public List<String> namesElsewhere(@Nullable CommandSender viewer) {
        List<String> names = new ArrayList<>();
        for (OnlinePlayer online : elsewhere(viewer)) {
            names.add(online.player().name());
        }
        return names;
    }

    public List<OnlinePlayer> staffElsewhere(@Nullable CommandSender viewer) {
        return players == null ? List.of() : players.staffElsewhere(levelOf(viewer));
    }

    public int staffElsewhereCount() {
        return players == null ? 0 : players.staffElsewhereCount();
    }

    public Optional<OnlinePlayer> findElsewhere(String name, @Nullable CommandSender viewer) {
        Objects.requireNonNull(name, "name");
        return players == null ? Optional.empty() : players.findElsewhere(name, levelOf(viewer));
    }

    public List<PlayerRef> everyoneElsewhere() {
        List<PlayerRef> everyone = new ArrayList<>();
        if (players != null) {
            for (OnlinePlayer online : players.elsewhere(NetworkPlayers.SEES_ALL)) {
                everyone.add(online.player());
            }
        }
        return everyone;
    }

    private int levelOf(@Nullable CommandSender viewer) {
        return viewer instanceof Player player
                ? seeLevel.applyAsInt(BukkitRefs.toRef(player))
                : NetworkPlayers.SEES_ALL;
    }
}
