package com.uxplima.uxmessentials.vanish.adapter.outbound;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.NetworkVanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;
import com.uxplima.uxmessentials.vanish.domain.VanishLevels;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VanishArgumentVisibility implements PlayerArgument.Visibility {

    private final VanishLevelResolver levels;
    private final NetworkVanishStore network;
    private final boolean tracked;

    public VanishArgumentVisibility(VanishLevelResolver levels, NetworkVanishStore network, boolean tracked) {
        this.levels = Objects.requireNonNull(levels, "levels");
        this.network = Objects.requireNonNull(network, "network");
        this.tracked = tracked;
    }

    @Override
    public boolean mayLocate(CommandSourceStack source, PlayerRef target) {
        if (!(source.getSender() instanceof Player viewer)) {
            return true;
        }
        int seeLevel = levels.seeLevel(BukkitRefs.toRef(viewer));
        Optional<VanishLevel> vanished = network.levelOf(target.uuid());
        if (vanished.isPresent()) {
            return VanishLevels.sees(seeLevel, vanished.get());
        }
        return tracked || seeLevel > VanishLevels.NO_SEE_LEVEL;
    }
}
