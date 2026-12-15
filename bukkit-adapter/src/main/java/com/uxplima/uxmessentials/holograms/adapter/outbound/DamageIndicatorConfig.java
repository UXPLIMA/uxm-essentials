package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record DamageIndicatorConfig(
        boolean enabled,
        boolean showForPlayers,
        boolean showForMobs,
        boolean showHeal,
        int durationTicks,
        String damageFormat,
        String critFormat,
        String healFormat) {

    public enum Kind {
        DAMAGE,
        CRIT,
        HEAL
    }

    private static final String AMOUNT_TOKEN = "{amount}";

    private static final String DAMAGE_FORMAT = "<bad>-{amount}";
    private static final String CRIT_FORMAT = "<warn><bold>-{amount} ✦";
    private static final String HEAL_FORMAT = "<good>+{amount}";

    private static final Map<String, String> SHIPPED_FORMATS = Map.of(
            "<red>-{amount}", DAMAGE_FORMAT,
            "<gold><bold>-{amount} ✦", CRIT_FORMAT,
            "<green>+{amount}", HEAL_FORMAT);

    private static final AtomicBoolean TOLD_SHIPPED_FORMATS = new AtomicBoolean();

    public DamageIndicatorConfig {
        Objects.requireNonNull(damageFormat, "damageFormat");
        Objects.requireNonNull(critFormat, "critFormat");
        Objects.requireNonNull(healFormat, "healFormat");
        if (durationTicks <= 0) {
            throw new IllegalArgumentException("durationTicks must be positive: " + durationTicks);
        }
    }

    public static DamageIndicatorConfig disabled() {
        return new DamageIndicatorConfig(false, true, true, true, 20, DAMAGE_FORMAT, CRIT_FORMAT, HEAL_FORMAT);
    }

    public static DamageIndicatorConfig fromConfig(ConfigStore config, Logger log) {
        return fromConfig(config, log, TOLD_SHIPPED_FORMATS);
    }

    static DamageIndicatorConfig fromConfig(ConfigStore config, Logger log, AtomicBoolean told) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(told, "told");
        boolean enabled = config.getBoolean("damage-indicators.enabled", false);
        String damage = config.getString("damage-indicators.damage-format", DAMAGE_FORMAT);
        String crit = config.getString("damage-indicators.crit-format", CRIT_FORMAT);
        String heal = config.getString("damage-indicators.heal-format", HEAL_FORMAT);
        boolean shipped = SHIPPED_FORMATS.containsKey(damage)
                || SHIPPED_FORMATS.containsKey(crit)
                || SHIPPED_FORMATS.containsKey(heal);
        if (enabled && shipped && told.compareAndSet(false, true)) {
            log.info("modules/holograms/config.conf still holds the shipped named-colour damage indicator formats;"
                    + " drawing them in the theme's bad, warn and good colours instead. Write your own format there to"
                    + " keep one of your own.");
        }
        return new DamageIndicatorConfig(
                enabled,
                config.getBoolean("damage-indicators.show-for-players", true),
                config.getBoolean("damage-indicators.show-for-mobs", true),
                config.getBoolean("damage-indicators.show-heal", true),
                config.getInt("damage-indicators.duration-ticks", 20),
                SHIPPED_FORMATS.getOrDefault(damage, damage),
                SHIPPED_FORMATS.getOrDefault(crit, crit),
                SHIPPED_FORMATS.getOrDefault(heal, heal));
    }

    public String format(double amount, Kind kind) {
        Objects.requireNonNull(kind, "kind");
        String template =
                switch (kind) {
                    case CRIT -> critFormat;
                    case HEAL -> healFormat;
                    case DAMAGE -> damageFormat;
                };
        return template.replace(AMOUNT_TOKEN, roundedMagnitude(amount));
    }

    private static String roundedMagnitude(double amount) {
        double rounded = Math.round(Math.abs(amount) * 10.0) / 10.0;
        if (rounded == Math.floor(rounded)) {
            return Long.toString((long) rounded);
        }
        return Double.toString(rounded);
    }
}
