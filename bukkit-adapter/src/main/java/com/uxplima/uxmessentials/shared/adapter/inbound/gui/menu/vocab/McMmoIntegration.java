package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.Nullable;

final class McMmoIntegration {

    private static final String PLUGIN = "mcMMO";
    private static final String USER_MANAGER = "com.gmail.nossr50.util.player.UserManager";
    private static final String MCMMO_PLAYER = "com.gmail.nossr50.datatypes.player.McMMOPlayer";

    private static final List<String> SKILL_ENUMS = List.of(
            "com.gmail.nossr50.datatypes.skills.PrimarySkillType",
            "com.gmail.nossr50.datatypes.skills.PrimarySkill",
            "com.gmail.nossr50.datatypes.skills.SkillType");

    private final Server server;
    private final Logger log;
    private final AtomicBoolean warned = new AtomicBoolean();

    private @Nullable Class<?> skillEnum;

    McMmoIntegration(Server server, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.log = Objects.requireNonNull(log, "log");
    }

    OptionalInt skillLevel(Player player, String skill) {
        if (skill.isBlank() || !present()) {
            return OptionalInt.empty();
        }
        try {
            Class<?> skills = skillEnum();
            Object type = skills.getMethod("valueOf", String.class)
                    .invoke(null, skill.strip().toUpperCase(Locale.ROOT));
            Object profile = profile(player);
            if (type == null || profile == null) {
                return OptionalInt.empty();
            }
            Object level = Class.forName(MCMMO_PLAYER)
                    .getMethod("getSkillLevel", skills)
                    .invoke(profile, type);
            return level instanceof Number number ? OptionalInt.of(number.intValue()) : OptionalInt.empty();
        } catch (ReflectiveOperationException | RuntimeException failure) {
            degrade(failure);
            return OptionalInt.empty();
        }
    }

    OptionalInt powerLevel(Player player) {
        if (!present()) {
            return OptionalInt.empty();
        }
        try {
            Object profile = profile(player);
            if (profile == null) {
                return OptionalInt.empty();
            }
            Object level =
                    Class.forName(MCMMO_PLAYER).getMethod("getPowerLevel").invoke(profile);
            return level instanceof Number number ? OptionalInt.of(number.intValue()) : OptionalInt.empty();
        } catch (ReflectiveOperationException | RuntimeException failure) {
            degrade(failure);
            return OptionalInt.empty();
        }
    }

    private boolean present() {
        return server.getPluginManager().isPluginEnabled(PLUGIN);
    }

    private @Nullable Object profile(Player player) throws ReflectiveOperationException {
        return Class.forName(USER_MANAGER).getMethod("getPlayer", Player.class).invoke(null, player);
    }

    private Class<?> skillEnum() throws ClassNotFoundException {
        Class<?> cached = skillEnum;
        if (cached != null) {
            return cached;
        }
        for (String candidate : SKILL_ENUMS) {
            try {
                Class<?> resolved = Class.forName(candidate);
                skillEnum = resolved;
                return resolved;
            } catch (ClassNotFoundException olderName) {
                // ignored
            }
        }
        throw new ClassNotFoundException("no mcMMO skill enum among " + SKILL_ENUMS);
    }

    private void degrade(Exception failure) {
        if (warned.compareAndSet(false, true)) {
            log.warn("event=menu_integration_reflection_failed integration={} reason={}", PLUGIN, failure.toString());
        }
    }
}
