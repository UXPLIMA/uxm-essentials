package com.uxplima.uxmessentials.holograms.adapter.outbound;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.holograms.domain.HologramName;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface HologramPageCycler {

    void cyclePage(Player viewer, HologramName name);
}
