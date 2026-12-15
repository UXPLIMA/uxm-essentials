package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.worlds.application.port.GameRuleCatalog;
import com.uxplima.uxmessentials.worlds.application.port.GameRuleCatalog.GameRuleType;
import com.uxplima.uxmessentials.worlds.application.port.WorldSettingApplier;
import com.uxplima.uxmessentials.worlds.domain.SpawnCodec;
import com.uxplima.uxmessentials.worlds.domain.WeatherLock;
import com.uxplima.uxmessentials.worlds.domain.WorldDifficulty;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.WorldProperties;
import com.uxplima.uxmessentials.worlds.domain.WorldSettings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitWorldSettingApplier implements WorldSettingApplier {

    private final Server server;
    private final GameRuleCatalog catalog;
    private final Logger log;

    public BukkitWorldSettingApplier(Server server, GameRuleCatalog catalog, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    @SuppressWarnings("deprecation")
    public void apply(WorldName name, WorldSettings settings) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(settings, "settings");
        World world = server.getWorld(name.value());
        if (world == null) {
            return;
        }
        world.setPVP(settings.get(WorldProperties.PVP));
        world.setDifficulty(toBukkit(settings.get(WorldProperties.DIFFICULTY)));
        world.setAllowMonsterSpawning(settings.get(WorldProperties.SPAWN_MONSTERS));
        applyTime(world, settings);
        applyWeather(world, settings);
        applySpawn(world, settings);
        applyGamerules(world, settings);
    }

    @SuppressWarnings("removal")
    private static void applyTime(World world, WorldSettings settings) {
        if (settings.rawValue(WorldProperties.TIME.key()).isEmpty()) {
            return;
        }
        Optional<Long> lock = settings.get(WorldProperties.TIME);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, lock.isEmpty());
        lock.ifPresent(world::setTime);
    }

    @SuppressWarnings("removal")
    private static void applyWeather(World world, WorldSettings settings) {
        if (settings.rawValue(WorldProperties.WEATHER.key()).isEmpty()) {
            return;
        }
        WeatherLock lock = settings.get(WorldProperties.WEATHER);
        if (lock == WeatherLock.NONE) {
            world.setGameRule(GameRule.DO_WEATHER_CYCLE, Boolean.TRUE);
            return;
        }
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, Boolean.FALSE);
        switch (lock) {
            case CLEAR -> {
                world.setStorm(false);
                world.setThundering(false);
            }
            case RAIN -> {
                world.setStorm(true);
                world.setThundering(false);
            }
            case THUNDER -> {
                world.setStorm(true);
                world.setThundering(true);
            }
            case NONE -> {}
        }
    }

    private static void applySpawn(World world, WorldSettings settings) {
        settings.spawn()
                .flatMap(SpawnCodec::parseComponents)
                .ifPresent(c -> world.setSpawnLocation((int) c[0], (int) c[1], (int) c[2], (float) c[3]));
    }

    private void applyGamerules(World world, WorldSettings settings) {
        Map<String, GameRule<?>> byName = gameRulesByName();
        settings.gamerules().forEach((rule, value) -> {
            GameRule<?> gameRule = byName.get(rule);
            if (gameRule == null) {
                return;
            }
            setRule(world, gameRule, value);
        });
    }

    @SuppressWarnings({"deprecation", "removal"})
    private static Map<String, GameRule<?>> gameRulesByName() {
        return Arrays.stream(GameRule.values()).collect(Collectors.toMap(GameRule::getName, Function.identity()));
    }

    @SuppressWarnings("unchecked")
    private void setRule(World world, GameRule<?> rule, String value) {
        try {
            if (catalog.typeOf(ruleName(rule)).orElse(GameRuleType.BOOLEAN) == GameRuleType.INTEGER) {
                world.setGameRule((GameRule<Integer>) rule, Integer.parseInt(value.strip()));
            } else {
                world.setGameRule((GameRule<Boolean>) rule, Boolean.parseBoolean(value));
            }
        } catch (RuntimeException bad) {
            log.warn("Skipping invalid gamerule {} = {}", ruleName(rule), value);
        }
    }

    @SuppressWarnings({"deprecation", "removal"})
    private static String ruleName(GameRule<?> rule) {
        return rule.getName();
    }

    private static Difficulty toBukkit(WorldDifficulty difficulty) {
        return switch (difficulty) {
            case PEACEFUL -> Difficulty.PEACEFUL;
            case EASY -> Difficulty.EASY;
            case NORMAL -> Difficulty.NORMAL;
            case HARD -> Difficulty.HARD;
        };
    }
}
