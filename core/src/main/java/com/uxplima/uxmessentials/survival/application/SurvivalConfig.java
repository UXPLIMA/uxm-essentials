package com.uxplima.uxmessentials.survival.application;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public record SurvivalConfig(
        boolean enabled,
        TreeFeller treeFeller,
        Veinminer veinminer,
        LeafDecay leafDecay,
        FarmProtect farmProtect,
        FarmAssist farmAssist,
        AnvilUnlocker anvilUnlocker,
        OnePlayerSleep onePlayerSleep,
        HeadDrop headDrop,
        AutoPickup autoPickup,
        AutoSmelt autoSmelt,
        AutoSell autoSell,
        AutoTool autoTool) {

    public SurvivalConfig {
        Objects.requireNonNull(treeFeller, "treeFeller");
        Objects.requireNonNull(veinminer, "veinminer");
        Objects.requireNonNull(leafDecay, "leafDecay");
        Objects.requireNonNull(farmProtect, "farmProtect");
        Objects.requireNonNull(farmAssist, "farmAssist");
        Objects.requireNonNull(anvilUnlocker, "anvilUnlocker");
        Objects.requireNonNull(onePlayerSleep, "onePlayerSleep");
        Objects.requireNonNull(headDrop, "headDrop");
        Objects.requireNonNull(autoPickup, "autoPickup");
        Objects.requireNonNull(autoSmelt, "autoSmelt");
        Objects.requireNonNull(autoSell, "autoSell");
        Objects.requireNonNull(autoTool, "autoTool");
    }

    public static SurvivalConfig from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        return new SurvivalConfig(
                config.getBoolean("enabled", true),
                TreeFeller.from(config),
                Veinminer.from(config),
                LeafDecay.from(config),
                FarmProtect.from(config),
                FarmAssist.from(config),
                AnvilUnlocker.from(config),
                OnePlayerSleep.from(config),
                HeadDrop.from(config),
                AutoPickup.from(config),
                AutoSmelt.from(config),
                AutoSell.from(config),
                AutoTool.from(config));
    }

    public record TreeFeller(
            boolean enabled,
            boolean requireAxe,
            boolean durabilityDrain,
            int durabilityMultiplier,
            int maxBlocks,
            double hungerCost,
            boolean sneakRequired,
            boolean replantSaplings) {

        public TreeFeller {
            maxBlocks = Math.max(1, maxBlocks);
            durabilityMultiplier = Math.max(0, durabilityMultiplier);
            if (!Double.isFinite(hungerCost) || hungerCost < 0) {
                throw new IllegalArgumentException("tree-feller hunger-cost must be finite and non-negative");
            }
        }

        static TreeFeller from(ConfigStore config) {
            return new TreeFeller(
                    config.getBoolean("tree-feller.enabled", true),
                    config.getBoolean("tree-feller.require-axe", true),
                    config.getBoolean("tree-feller.durability-drain", true),
                    config.getInt("tree-feller.durability-multiplier", 1),
                    config.getInt("tree-feller.max-blocks", 64),
                    config.getDouble("tree-feller.hunger-cost", 0.0),
                    config.getBoolean("tree-feller.sneak-required", false),
                    config.getBoolean("tree-feller.replant-saplings", true));
        }
    }

    public record Veinminer(
            boolean enabled,
            List<String> blocks,
            int maxBlocks,
            boolean toolDurability,
            double hungerCost,
            boolean sneakRequired) {

        private static final List<String> DEFAULT_BLOCKS = List.of(
                "COAL_ORE",
                "DEEPSLATE_COAL_ORE",
                "IRON_ORE",
                "DEEPSLATE_IRON_ORE",
                "COPPER_ORE",
                "DEEPSLATE_COPPER_ORE",
                "GOLD_ORE",
                "DEEPSLATE_GOLD_ORE",
                "REDSTONE_ORE",
                "DEEPSLATE_REDSTONE_ORE",
                "LAPIS_ORE",
                "DEEPSLATE_LAPIS_ORE",
                "DIAMOND_ORE",
                "DEEPSLATE_DIAMOND_ORE",
                "EMERALD_ORE",
                "DEEPSLATE_EMERALD_ORE",
                "NETHER_GOLD_ORE",
                "NETHER_QUARTZ_ORE",
                "ANCIENT_DEBRIS");

        public Veinminer {
            Objects.requireNonNull(blocks, "blocks");
            blocks = List.copyOf(blocks);
            maxBlocks = Math.max(1, maxBlocks);
            if (!Double.isFinite(hungerCost) || hungerCost < 0) {
                throw new IllegalArgumentException("veinminer hunger-cost must be finite and non-negative");
            }
        }

        static Veinminer from(ConfigStore config) {
            return new Veinminer(
                    config.getBoolean("veinminer.enabled", true),
                    config.getStringList("veinminer.blocks", DEFAULT_BLOCKS),
                    config.getInt("veinminer.max-blocks", 64),
                    config.getBoolean("veinminer.tool-durability", true),
                    config.getDouble("veinminer.hunger-cost", 0.0),
                    config.getBoolean("veinminer.sneak-required", true));
        }
    }

    public record LeafDecay(boolean enabled, int radius, int delayTicks) {

        public LeafDecay {
            radius = Math.max(1, radius);
            delayTicks = Math.max(0, delayTicks);
        }

        static LeafDecay from(ConfigStore config) {
            return new LeafDecay(
                    config.getBoolean("leaf-decay.enabled", true),
                    config.getInt("leaf-decay.radius", 4),
                    config.getInt("leaf-decay.delay-ticks", 4));
        }
    }

    public record FarmProtect(boolean enabled) {

        static FarmProtect from(ConfigStore config) {
            return new FarmProtect(config.getBoolean("farmprotect.enabled", true));
        }
    }

    public record FarmAssist(boolean enabled, List<String> crops) {

        private static final List<String> DEFAULT_CROPS =
                List.of("WHEAT", "CARROTS", "POTATOES", "BEETROOTS", "NETHER_WART");

        public FarmAssist {
            Objects.requireNonNull(crops, "crops");
            crops = List.copyOf(crops);
        }

        static FarmAssist from(ConfigStore config) {
            return new FarmAssist(
                    config.getBoolean("farmassist.enabled", true),
                    config.getStringList("farmassist.crops", DEFAULT_CROPS));
        }
    }

    public record AnvilUnlocker(boolean enabled, boolean removeLevelLimit, boolean removeCostLimit) {

        static AnvilUnlocker from(ConfigStore config) {
            return new AnvilUnlocker(
                    config.getBoolean("anvilunlocker.enabled", true),
                    config.getBoolean("anvilunlocker.remove-level-limit", true),
                    config.getBoolean("anvilunlocker.remove-cost-limit", false));
        }
    }

    public record OnePlayerSleep(boolean enabled, int requiredPercent, int requiredCount) {

        public OnePlayerSleep {
            requiredPercent = Math.max(0, Math.min(100, requiredPercent));
            requiredCount = Math.max(0, requiredCount);
        }

        static OnePlayerSleep from(ConfigStore config) {
            return new OnePlayerSleep(
                    config.getBoolean("oneplayersleep.enabled", true),
                    config.getInt("oneplayersleep.required-percent", 50),
                    config.getInt("oneplayersleep.required-count", 1));
        }
    }

    public record HeadDrop(boolean enabled, boolean playerHeadOnPvp, double mobChance, Map<String, Double> mobs) {

        public HeadDrop {
            if (!Double.isFinite(mobChance)) {
                throw new IllegalArgumentException("headdrop mob-chance must be finite");
            }
            mobChance = Math.max(0.0, Math.min(100.0, mobChance));
            Objects.requireNonNull(mobs, "mobs");
            mobs = Map.copyOf(mobs);
        }

        static HeadDrop from(ConfigStore config) {
            double mobChance = config.getDouble("headdrop.mob-chance", 0.0);
            Map<String, Double> overrides = new LinkedHashMap<>();
            for (String mob : config.getKeys("headdrop.mobs")) {
                overrides.put(mob, config.getDouble("headdrop.mobs." + mob, mobChance));
            }
            return new HeadDrop(
                    config.getBoolean("headdrop.enabled", true),
                    config.getBoolean("headdrop.player-head-on-pvp", true),
                    mobChance,
                    overrides);
        }
    }

    public record AutoPickup(boolean enabled, boolean transferXp) {

        static AutoPickup from(ConfigStore config) {
            return new AutoPickup(
                    config.getBoolean("autopickup.enabled", true), config.getBoolean("autopickup.transfer-xp", false));
        }
    }

    public record AutoSmelt(boolean enabled, Map<String, String> smelt) {

        private static final Map<String, String> DEFAULT_SMELT = Map.of(
                "RAW_IRON", "IRON_INGOT",
                "RAW_GOLD", "GOLD_INGOT",
                "RAW_COPPER", "COPPER_INGOT",
                "ANCIENT_DEBRIS", "NETHERITE_SCRAP");

        public AutoSmelt {
            Objects.requireNonNull(smelt, "smelt");
            smelt = Map.copyOf(smelt);
        }

        static AutoSmelt from(ConfigStore config) {
            Map<String, String> smelt = new LinkedHashMap<>();
            List<String> keys = config.getKeys("autosmelt.smelt");
            if (keys.isEmpty()) {
                smelt.putAll(DEFAULT_SMELT);
            } else {
                for (String raw : keys) {
                    smelt.put(raw, config.getString("autosmelt.smelt." + raw, raw));
                }
            }
            return new AutoSmelt(config.getBoolean("autosmelt.enabled", true), smelt);
        }
    }

    public record AutoSell(
            boolean enabled, Map<String, BigDecimal> prices, SaleNotice notice, int noticeIntervalSeconds) {

        private static final Map<String, BigDecimal> DEFAULT_PRICES = Map.ofEntries(
                Map.entry("COAL", BigDecimal.valueOf(2)),
                Map.entry("IRON_INGOT", BigDecimal.valueOf(8)),
                Map.entry("COPPER_INGOT", BigDecimal.valueOf(4)),
                Map.entry("GOLD_INGOT", BigDecimal.valueOf(12)),
                Map.entry("REDSTONE", BigDecimal.valueOf(1)),
                Map.entry("LAPIS_LAZULI", BigDecimal.valueOf(2)),
                Map.entry("DIAMOND", BigDecimal.valueOf(80)),
                Map.entry("EMERALD", BigDecimal.valueOf(60)),
                Map.entry("QUARTZ", BigDecimal.valueOf(3)),
                Map.entry("NETHERITE_SCRAP", BigDecimal.valueOf(120)));

        public AutoSell {
            Objects.requireNonNull(prices, "prices");
            Objects.requireNonNull(notice, "notice");
            prices = Map.copyOf(prices);
            noticeIntervalSeconds = Math.max(0, noticeIntervalSeconds);
        }

        static AutoSell from(ConfigStore config) {
            Map<String, BigDecimal> prices = new LinkedHashMap<>();
            List<String> keys = config.getKeys("autosell.prices");
            if (keys.isEmpty()) {
                prices.putAll(DEFAULT_PRICES);
            } else {
                for (String material : keys) {
                    prices.put(material, BigDecimal.valueOf(config.getDouble("autosell.prices." + material, 0.0)));
                }
            }
            return new AutoSell(
                    config.getBoolean("autosell.enabled", true),
                    prices,
                    SaleNotice.parse(config.getString("autosell.notify.mode", SaleNotice.ACTIONBAR.name())),
                    config.getInt("autosell.notify.interval-seconds", 3));
        }
    }

    public enum SaleNotice {
        ACTIONBAR,
        CHAT,
        OFF;

        static SaleNotice parse(String raw) {
            for (SaleNotice mode : values()) {
                if (mode.name().equalsIgnoreCase(raw.trim())) {
                    return mode;
                }
            }
            return ACTIONBAR;
        }
    }

    public record AutoTool(boolean enabled) {

        static AutoTool from(ConfigStore config) {
            return new AutoTool(config.getBoolean("autotool.enabled", true));
        }
    }
}
