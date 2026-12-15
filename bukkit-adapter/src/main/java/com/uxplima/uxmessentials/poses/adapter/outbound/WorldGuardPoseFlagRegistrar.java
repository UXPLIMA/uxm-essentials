package com.uxplima.uxmessentials.poses.adapter.outbound;

import java.lang.reflect.Constructor;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.Server;

import com.uxplima.uxmlib.hook.region.WorldGuardReflection;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldGuardPoseFlagRegistrar {

    private WorldGuardPoseFlagRegistrar() {}

    public static void register(Server server, Logger log) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(log, "log");
        if (!WorldGuardReflection.isInstalled(server)) {
            return;
        }
        try {
            registerAll();
        } catch (ReflectiveOperationException | RuntimeException failure) {
            log.log(Level.WARNING, "Could not register poses WorldGuard flags: " + failure, failure);
        }
    }

    private static void registerAll() throws ReflectiveOperationException {
        Object registry = WorldGuardReflection.flagRegistry();
        Constructor<?> stateFlag = Class.forName("com.sk89q.worldguard.protection.flags.StateFlag")
                .getConstructor(String.class, boolean.class);
        for (String name : WorldGuardPoseFlags.FLAG_NAMES) {
            registerOne(registry, stateFlag, name);
        }
    }

    private static void registerOne(Object registry, Constructor<?> stateFlag, String name)
            throws ReflectiveOperationException {
        Object existing = registry.getClass().getMethod("get", String.class).invoke(registry, name);
        if (existing != null) {
            return;
        }
        Object flag = stateFlag.newInstance(name, true);
        Class<?> flagType = Class.forName("com.sk89q.worldguard.protection.flags.Flag");
        registry.getClass().getMethod("register", flagType).invoke(registry, flag);
    }
}
