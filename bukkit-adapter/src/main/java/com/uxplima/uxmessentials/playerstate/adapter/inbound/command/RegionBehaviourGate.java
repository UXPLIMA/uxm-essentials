package com.uxplima.uxmessentials.playerstate.adapter.inbound.command;

import org.bukkit.entity.Player;

import org.jspecify.annotations.NullMarked;

@NullMarked
@FunctionalInterface
public interface RegionBehaviourGate {

    RegionBehaviourGate NONE = (player, behaviour) -> false;

    boolean denies(Player player, String behaviour);
}
