package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

@NullMarked
final class LocationNodes {

    private LocationNodes() {}

    static @Nullable EssXLocation read(ConfigurationNode node) {
        String world = node.node("world-name").getString();
        if (world == null || world.isBlank()) {
            world = node.node("world").getString();
        }
        if (world == null || world.isBlank()) {
            return null;
        }
        return new EssXLocation(
                world,
                node.node("x").getDouble(),
                node.node("y").getDouble(),
                node.node("z").getDouble(),
                (float) node.node("yaw").getDouble(),
                (float) node.node("pitch").getDouble());
    }
}
