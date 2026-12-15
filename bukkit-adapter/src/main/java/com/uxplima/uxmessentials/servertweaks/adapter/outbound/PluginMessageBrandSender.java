package com.uxplima.uxmessentials.servertweaks.adapter.outbound;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PluginMessageBrandSender implements ServerBrandSender {

    public static final String BRAND_CHANNEL = "minecraft:brand";

    private final Plugin plugin;
    private final byte[] payload;

    public PluginMessageBrandSender(Plugin plugin, String brand) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.payload = BrandPayload.encode(Objects.requireNonNull(brand, "brand"));
    }

    @Override
    public void send(Player player) {
        Objects.requireNonNull(player, "player");
        player.sendPluginMessage(plugin, BRAND_CHANNEL, payload.clone());
    }
}
