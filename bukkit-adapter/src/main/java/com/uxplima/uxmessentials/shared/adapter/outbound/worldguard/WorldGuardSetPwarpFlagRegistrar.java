package com.uxplima.uxmessentials.shared.adapter.outbound.worldguard;

import java.lang.reflect.Constructor;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.Server;

import com.uxplima.uxmlib.hook.region.WorldGuardReflection;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldGuardSetPwarpFlagRegistrar {

    static final String FLAG_NAME = "set-pwarp";

    private WorldGuardSetPwarpFlagRegistrar() {}

    public static void register(Server server, Logger log) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(log, "log");
        if (!WorldGuardReflection.isInstalled(server)) {
            return;
        }
        try {
            registerFlag();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            log.log(Level.WARNING, "Could not register the set-pwarp WorldGuard flag: " + failure, failure);
        }
    }

    private static void registerFlag() throws ReflectiveOperationException {
        Object registry = WorldGuardReflection.flagRegistry();
        Object existing = registry.getClass().getMethod("get", String.class).invoke(registry, FLAG_NAME);
        if (existing != null) {
            return;
        }
        Constructor<?> stateFlag = Class.forName("com.sk89q.worldguard.protection.flags.StateFlag")
                .getConstructor(String.class, boolean.class);
        Object flag = stateFlag.newInstance(FLAG_NAME, true);
        Class<?> flagType = Class.forName("com.sk89q.worldguard.protection.flags.Flag");
        registry.getClass().getMethod("register", flagType).invoke(registry, flag);
    }
}
