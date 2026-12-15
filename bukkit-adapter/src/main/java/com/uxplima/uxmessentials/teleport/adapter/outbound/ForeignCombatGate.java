package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.adapter.outbound.OwningThreadReads;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.port.CombatGate;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ForeignCombatGate implements CombatGate {

    private static final String COMBATLOGX = "CombatLogX";
    private static final String PVPMANAGER = "PvPManager";
    private static final String COMBAT_PLAYER_CLASS = "me.chancesd.pvpmanager.player.CombatPlayer";

    private final Server server;
    private final OwningThreadReads reads;
    private final Logger log;

    private @Nullable Method combatLogXManager;
    private @Nullable Method combatLogXInCombat;
    private @Nullable Method pvpManagerGet;
    private @Nullable Method pvpManagerInCombat;
    private boolean unavailableLogged;

    public ForeignCombatGate(Server server, OwningThreadReads reads, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.reads = Objects.requireNonNull(reads, "reads");
        this.log = Objects.requireNonNull(log, "log");
    }

    public static List<String> supportedPlugins() {
        return List.of(COMBATLOGX, PVPMANAGER);
    }

    public static boolean anyPresent(Server server) {
        Objects.requireNonNull(server, "server");
        return supportedPlugins().stream().anyMatch(name -> present(server, name));
    }

    @Override
    public boolean isTagged(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return reads.forPlayer(who, () -> isTaggedNow(who), false, true);
    }

    private boolean isTaggedNow(PlayerRef who) {
        Player player = server.getPlayer(who.uuid());
        if (player == null) {
            return false;
        }
        return taggedByCombatLogX(player) || taggedByPvpManager(player);
    }

    private boolean taggedByCombatLogX(Player player) {
        Plugin plugin = server.getPluginManager().getPlugin(COMBATLOGX);
        if (plugin == null || !plugin.isEnabled()) {
            return false;
        }
        try {
            if (combatLogXManager == null) {
                combatLogXManager = plugin.getClass().getMethod("getCombatManager");
            }
            Object manager = combatLogXManager.invoke(plugin);
            if (manager == null) {
                return false;
            }
            if (combatLogXInCombat == null) {
                combatLogXInCombat = manager.getClass().getMethod("isInCombat", Player.class);
            }
            return Boolean.TRUE.equals(combatLogXInCombat.invoke(manager, player));
        } catch (Throwable failure) {
            return degrade(COMBATLOGX, failure);
        }
    }

    private boolean taggedByPvpManager(Player player) {
        if (!present(server, PVPMANAGER)) {
            return false;
        }
        try {
            if (pvpManagerGet == null) {
                pvpManagerGet = Class.forName(COMBAT_PLAYER_CLASS).getMethod("get", Player.class);
            }
            Object combatPlayer = pvpManagerGet.invoke(null, player);
            if (combatPlayer == null) {
                return false;
            }
            if (pvpManagerInCombat == null) {
                pvpManagerInCombat = combatPlayer.getClass().getMethod("isInCombat");
            }
            return Boolean.TRUE.equals(pvpManagerInCombat.invoke(combatPlayer));
        } catch (Throwable failure) {
            return degrade(PVPMANAGER, failure);
        }
    }

    private static boolean present(Server server, String pluginName) {
        Plugin plugin = server.getPluginManager().getPlugin(pluginName);
        return plugin != null && plugin.isEnabled();
    }

    private boolean degrade(String provider, Throwable cause) {
        if (!unavailableLogged) {
            unavailableLogged = true;
            log.warn("event=combat_tag_lookup_failed provider={} reason={}", provider, cause);
        }
        return false;
    }
}
