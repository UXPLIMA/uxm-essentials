package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;

import com.google.common.base.Splitter;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRegistryKeys;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;

public final class SoundActions {

    private SoundActions() {}

    public static void register(MenuBindings bindings, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(log, "log");
        Consumer<MenuActionContext> broadcast = safe("broadcast-sound", log, SoundActions::broadcastSound);
        bindings.action("broadcast-sound", broadcast);
        bindings.action("soundall", broadcast);
        Consumer<MenuActionContext> raw = safe("rawsound", log, SoundActions::rawSound);
        bindings.action("rawsound", raw);
        bindings.action("raw-sound", raw);
    }

    private static Consumer<MenuActionContext> safe(String action, Logger log, Consumer<MenuActionContext> body) {
        return ctx -> {
            try {
                body.accept(ctx);
            } catch (RuntimeException failure) {
                log.warn("event=menu_sound_action_failed action={} value={}", action, ctx.arg());
            }
        };
    }

    private static void broadcastSound(MenuActionContext ctx) {
        SoundArg sound = SoundArg.parse(ctx.arg());
        if (sound.key().isBlank()) {
            return;
        }
        String key = BukkitRegistryKeys.soundKeyName(sound.key());
        for (Player online : Bukkit.getOnlinePlayers()) {
            var at = Objects.requireNonNull(online.getLocation(), "player location");
            online.playSound(at, key, sound.volume(), sound.pitch());
        }
    }

    private static void rawSound(MenuActionContext ctx) {
        SoundArg sound = SoundArg.parse(ctx.arg());
        if (sound.key().isBlank()) {
            return;
        }
        Sound played = Sound.sound(Key.key(sound.key()), Sound.Source.MASTER, sound.volume(), sound.pitch());
        ctx.player().playSound(played);
    }

    public record SoundArg(String key, float volume, float pitch) {

        private static final float DEFAULT = 1f;

        public SoundArg {
            Objects.requireNonNull(key, "key");
        }

        public static SoundArg parse(String value) {
            Objects.requireNonNull(value, "value");
            List<String> tokens = Splitter.onPattern("\\s+").omitEmptyStrings().splitToList(value.strip());
            if (tokens.isEmpty()) {
                return new SoundArg("", DEFAULT, DEFAULT);
            }
            float volume = tokens.size() > 1 ? floatOrDefault(tokens.get(1)) : DEFAULT;
            float pitch = tokens.size() > 2 ? floatOrDefault(tokens.get(2)) : DEFAULT;
            return new SoundArg(tokens.get(0), volume, pitch);
        }

        private static float floatOrDefault(String token) {
            try {
                return Float.parseFloat(token.strip());
            } catch (NumberFormatException notANumber) {
                return DEFAULT;
            }
        }
    }
}
