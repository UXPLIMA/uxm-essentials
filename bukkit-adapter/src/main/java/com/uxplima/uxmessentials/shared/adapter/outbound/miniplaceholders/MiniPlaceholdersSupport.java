package com.uxplima.uxmessentials.shared.adapter.outbound.miniplaceholders;

import org.bukkit.Bukkit;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import io.github.miniplaceholders.api.MiniPlaceholders;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MiniPlaceholdersSupport {

    private static final String PLUGIN_NAME = "MiniPlaceholders";

    private MiniPlaceholdersSupport() {}

    public static boolean isPresent() {
        return Bukkit.getPluginManager().getPlugin(PLUGIN_NAME) != null;
    }

    public static TagResolver globalResolver() {
        if (!isPresent()) {
            return TagResolver.empty();
        }
        return MiniPlaceholders.globalPlaceholders();
    }
}
