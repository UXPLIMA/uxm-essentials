package com.uxplima.uxmessentials.villagers.application;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.villagers.domain.FollowRange;
import com.uxplima.uxmessentials.villagers.domain.VillagerProtectionPolicy;

public record VillagersConfig(
        boolean enabled,
        InfiniteTrading infiniteTrading,
        Restock restock,
        InstantRestock instantRestock,
        DisableTrades disableTrades,
        TradeManager tradeManager,
        ClickToTrade clickToTrade,
        Protect protect,
        Bucket bucket,
        Follow follow,
        Leash leash) {

    public VillagersConfig {
        Objects.requireNonNull(infiniteTrading, "infiniteTrading");
        Objects.requireNonNull(restock, "restock");
        Objects.requireNonNull(instantRestock, "instantRestock");
        Objects.requireNonNull(disableTrades, "disableTrades");
        Objects.requireNonNull(tradeManager, "tradeManager");
        Objects.requireNonNull(clickToTrade, "clickToTrade");
        Objects.requireNonNull(protect, "protect");
        Objects.requireNonNull(bucket, "bucket");
        Objects.requireNonNull(follow, "follow");
        Objects.requireNonNull(leash, "leash");
    }

    public static VillagersConfig from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        return new VillagersConfig(
                config.getBoolean("enabled", true),
                InfiniteTrading.from(config),
                Restock.from(config),
                InstantRestock.from(config),
                DisableTrades.from(config),
                TradeManager.from(config),
                ClickToTrade.from(config),
                Protect.from(config),
                Bucket.from(config),
                Follow.from(config),
                Leash.from(config));
    }

    public record InfiniteTrading(boolean enabled) {

        static InfiniteTrading from(ConfigStore config) {
            return new InfiniteTrading(config.getBoolean("infinite-trading.enabled", true));
        }
    }

    public record Restock(boolean enabled, int intervalSeconds) {

        private static final int DEFAULT_INTERVAL_SECONDS = 600;

        public Restock {
            intervalSeconds = Math.max(1, intervalSeconds);
        }

        static Restock from(ConfigStore config) {
            return new Restock(
                    config.getBoolean("restock.enabled", true),
                    config.getInt("restock.interval-seconds", DEFAULT_INTERVAL_SECONDS));
        }

        public Duration interval() {
            return Duration.ofSeconds(intervalSeconds);
        }
    }

    public record InstantRestock(boolean enabled) {

        static InstantRestock from(ConfigStore config) {
            return new InstantRestock(config.getBoolean("instant-restock.enabled", false));
        }
    }

    public record DisableTrades(boolean enabled) {

        static DisableTrades from(ConfigStore config) {
            return new DisableTrades(config.getBoolean("disable-trades.enabled", false));
        }
    }

    public record TradeManager(boolean enabled) {

        static TradeManager from(ConfigStore config) {
            return new TradeManager(config.getBoolean("trade-manager.enabled", true));
        }
    }

    public record ClickToTrade(boolean enabled) {

        static ClickToTrade from(ConfigStore config) {
            return new ClickToTrade(config.getBoolean("click-to-trade.enabled", true));
        }
    }

    public record Protect(
            boolean enabled,
            boolean all,
            boolean fromZombies,
            boolean fromLightning,
            boolean fromDamage,
            boolean noDespawn) {

        static Protect from(ConfigStore config) {
            return new Protect(
                    config.getBoolean("protect.enabled", true),
                    config.getBoolean("protect.all", false),
                    config.getBoolean("protect.from-zombies", true),
                    config.getBoolean("protect.from-lightning", true),
                    config.getBoolean("protect.from-damage", true),
                    config.getBoolean("protect.no-despawn", true));
        }

        public VillagerProtectionPolicy policy() {
            return new VillagerProtectionPolicy(enabled, all, fromZombies, fromLightning, fromDamage, noDespawn);
        }
    }

    public record Bucket(boolean enabled) {

        static Bucket from(ConfigStore config) {
            return new Bucket(config.getBoolean("bucket.enabled", false));
        }
    }

    public record Follow(boolean enabled, double speed, int range) {

        private static final double DEFAULT_SPEED = 1.0;
        private static final int DEFAULT_RANGE = 16;

        public Follow {
            if (!(speed > 0) || !Double.isFinite(speed)) {
                speed = DEFAULT_SPEED;
            }
            range = Math.max(1, range);
        }

        static Follow from(ConfigStore config) {
            return new Follow(
                    config.getBoolean("follow.enabled", true),
                    config.getDouble("follow.speed", DEFAULT_SPEED),
                    config.getInt("follow.range", DEFAULT_RANGE));
        }

        public FollowRange followRange() {
            return new FollowRange(range);
        }
    }

    public record Leash(boolean enabled) {

        static Leash from(ConfigStore config) {
            return new Leash(config.getBoolean("leash.enabled", false));
        }
    }
}
