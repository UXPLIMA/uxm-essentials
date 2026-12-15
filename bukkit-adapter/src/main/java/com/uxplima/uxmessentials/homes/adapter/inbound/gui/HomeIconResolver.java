package com.uxplima.uxmessentials.homes.adapter.inbound.gui;

import java.util.Optional;

import org.bukkit.Material;

import com.uxplima.uxmessentials.homes.domain.HomeIcon;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class HomeIconResolver {

    private HomeIconResolver() {}

    static Material resolve(Optional<HomeIcon> icon, Material fallback) {
        if (icon.isEmpty()) {
            return fallback;
        }
        Material matched = Material.matchMaterial(icon.get().materialName());
        return matched != null && !matched.isAir() ? matched : fallback;
    }
}
