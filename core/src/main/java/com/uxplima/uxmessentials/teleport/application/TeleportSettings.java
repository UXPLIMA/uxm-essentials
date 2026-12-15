package com.uxplima.uxmessentials.teleport.application;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.uxplima.uxmessentials.shared.application.permission.RenamedPermissions;
import com.uxplima.uxmessentials.shared.application.permission.TeleportPermissions;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.domain.ArrivalGraceSettings;
import com.uxplima.uxmessentials.teleport.domain.BackCapturePolicy;
import com.uxplima.uxmessentials.teleport.domain.BiomeName;
import com.uxplima.uxmessentials.teleport.domain.BlockTypeName;
import com.uxplima.uxmessentials.teleport.domain.CooldownStartPhase;
import com.uxplima.uxmessentials.teleport.domain.RespawnChain;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchPolicy;
import com.uxplima.uxmessentials.teleport.domain.TeleportCauseCategory;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.teleport.domain.WarmupCancelToggles;
import com.uxplima.uxmessentials.teleport.domain.YBand;

public final class TeleportSettings {

    private final ConfigStore config;

    public TeleportSettings(ConfigStore config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public CooldownStartPhase cooldownStartPhase() {
        String raw = config.getString("cooldown-start-phase", "teleport").trim().toUpperCase(java.util.Locale.ROOT);
        return switch (raw) {
            case "REQUEST" -> CooldownStartPhase.REQUEST;
            case "ACCEPT" -> CooldownStartPhase.ACCEPT;
            default -> CooldownStartPhase.TELEPORT;
        };
    }

    public Duration requestTtl() {
        return Duration.ofSeconds(Math.max(1, config.getInt("request-ttl-seconds", 60)));
    }

    public boolean singleRequestDisplace() {
        return config.getBoolean("single-request-displace", true);
    }

    public long defaultWarmupSeconds() {
        return Math.max(0, config.getInt("default-warmup", 3));
    }

    public long defaultCooldownSeconds() {
        return Math.max(0, config.getInt("default-cooldown", 5));
    }

    public long verbCooldownOverrideSeconds(TeleportKind kind) {
        Objects.requireNonNull(kind, "kind");
        return cooldownVerb(kind)
                .map(verb -> config.getInt("cooldowns." + verb, -1))
                .orElse(-1);
    }

    private static java.util.Optional<String> cooldownVerb(TeleportKind kind) {
        return switch (kind) {
            case BACK -> java.util.Optional.of("back");
            case HOME -> java.util.Optional.of("home");
            case WARP -> java.util.Optional.of("warp");
            case SPAWN -> java.util.Optional.of("spawn");
            case RANDOM -> java.util.Optional.of("rtp");
            case REQUEST, RESPAWN, ADMIN, POSITIONAL -> java.util.Optional.empty();
        };
    }

    public WarmupCancelToggles cancelToggles() {
        return new WarmupCancelToggles(
                config.getBoolean("warmup.cancel-on-move", true),
                config.getBoolean("warmup.cancel-on-rotate", false),
                config.getBoolean("warmup.cancel-on-damage", false),
                config.getBoolean("warmup.cancel-on-interact", false),
                Math.max(0.0, config.getDouble("warmup.move-threshold", 0.0)));
    }

    public boolean teleportToCenter() {
        return config.getBoolean("teleport-to-center", true);
    }

    public boolean arrivalTitle() {
        return config.getBoolean("arrival-title", true);
    }

    public ArrivalEffect arrivalEffect(TeleportKind kind) {
        Objects.requireNonNull(kind, "kind");
        if (!config.getBoolean("arrival-effects", true)) {
            return ArrivalEffect.NONE;
        }
        String base = "effects." + configKey(kind);
        if (!config.getBoolean(base + ".enabled", false)) {
            return ArrivalEffect.NONE;
        }
        return new ArrivalEffect(
                true,
                config.getString(base + ".sound", ""),
                config.getDouble(base + ".sound-volume", 1.0),
                config.getDouble(base + ".sound-pitch", 1.0),
                config.getString(base + ".particle", ""),
                config.getInt(base + ".particle-count", 0),
                config.getDouble(base + ".particle-spread", 0.0));
    }

    public List<String> getArrivalMessages(TeleportKind kind) {
        Objects.requireNonNull(kind, "kind");
        String key = configKey(kind);

        String oldType =
                config.getString("arrival-messages." + key + ".type", "").trim();
        if (!oldType.isEmpty()) {
            boolean enabled = config.getBoolean("arrival-messages." + key + ".enabled", true);
            if (!enabled) {
                return List.of();
            }
            String message = config.getString("arrival-messages." + key + ".message", "teleport.arrived.title")
                    .trim();
            return List.of(oldType.toUpperCase(java.util.Locale.ROOT) + ";" + message);
        }

        List<String> defaultMsgs = defaultMessages(kind);
        return config.getStringList("arrival-messages." + key, defaultMsgs);
    }

    private static String configKey(TeleportKind kind) {
        return switch (kind) {
            case REQUEST -> "request";
            case BACK -> "back";
            case RANDOM -> "rtp";
            case SPAWN -> "spawn";
            case HOME -> "home";
            case WARP -> "warp";
            case RESPAWN -> "respawn";
            case ADMIN -> "admin";
            case POSITIONAL -> "positional";
        };
    }

    private static List<String> defaultMessages(TeleportKind kind) {
        return switch (kind) {
            case HOME, SPAWN, RANDOM, BACK, REQUEST, POSITIONAL -> List.of("TITLE;teleport.arrived.title;150;700;300");
            case WARP, RESPAWN, ADMIN -> List.of();
        };
    }

    public BackCapturePolicy backCapturePolicy() {
        List<String> raw = config.getStringList("back.ignored-causes", List.of("ender_pearl", "chorus_fruit"));
        java.util.Set<TeleportCauseCategory> ignored = raw.stream()
                .map(TeleportSettings::parseCause)
                .flatMap(java.util.Optional::stream)
                .collect(java.util.stream.Collectors.toCollection(
                        () -> java.util.EnumSet.noneOf(TeleportCauseCategory.class)));
        return new BackCapturePolicy(ignored);
    }

    private static java.util.Optional<TeleportCauseCategory> parseCause(String raw) {
        String token = raw.trim().toUpperCase(java.util.Locale.ROOT);
        try {
            return java.util.Optional.of(TeleportCauseCategory.valueOf(token));
        } catch (IllegalArgumentException unknown) {
            return java.util.Optional.empty();
        }
    }

    public boolean backOnDeathEnabled() {
        return config.getBoolean("back.on-death", true);
    }

    public long backDeathDelaySeconds() {
        return Math.max(0, config.getInt("back.death-delay-seconds", 0));
    }

    public SafeSearchPolicy safeSearchPolicy() {
        List<String> excluded = config.getStringList("rtp.excluded-biomes", List.of("ocean", "deep_ocean", "river"));
        List<String> avoid = config.getStringList("rtp.avoid-blocks", List.of("lava", "magma_block", "fire", "cactus"));
        return new SafeSearchPolicy(
                excluded.stream().map(BiomeName::of).collect(java.util.stream.Collectors.toSet()),
                avoid.stream().map(BlockTypeName::of).collect(java.util.stream.Collectors.toSet()),
                rtpYBand(),
                respectClaims() || respectWorldguard());
    }

    public boolean respectClaims() {
        return config.getBoolean("rtp.respect-claims", true);
    }

    public boolean respectWorldguard() {
        return config.getBoolean("rtp.respect-worldguard", true);
    }

    public YBand rtpYBand() {
        int minY = config.getInt("rtp.min-y", Integer.MIN_VALUE);
        int maxY = config.getInt("rtp.max-y", Integer.MAX_VALUE);
        if (maxY < minY) {
            return YBand.unbounded();
        }
        return new YBand(minY, maxY);
    }

    public boolean spawnOnFirstJoin() {
        return config.getBoolean("spawn.first-join", true);
    }

    public boolean spawnOnEveryJoin() {
        return config.getBoolean("spawn.every-join", false);
    }

    public String joinSpawnExemptPermission() {
        return RenamedPermissions.current(
                config.getString("spawn.exempt-permission", TeleportPermissions.SPAWN_JOIN_EXEMPT));
    }

    public boolean spawnOnRespawn() {
        return config.getBoolean("spawn.respawn", true);
    }

    public RespawnChain respawnChain(WorldRef world) {
        Objects.requireNonNull(world, "world");
        if (!spawnOnRespawn()) {
            return RespawnChain.parse(List.of());
        }
        List<String> missing = List.of("__uxmessentials_missing_respawn_chain__");
        List<String> tokens = config.getStringList("respawn.chain." + world.name(), missing);
        if (tokens.equals(missing)) {
            tokens = config.getStringList("spawn.respawn-chain", List.of("bed", "anchor", "spawn"));
        }
        return RespawnChain.parse(tokens);
    }

    public java.util.Optional<String> rtpFallbackWorld(WorldRef world) {
        Objects.requireNonNull(world, "world");
        String name = config.getString("rtp.fallback-world." + world.name(), "");
        return name.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(name);
    }

    public BigDecimal rtpCost() {
        return BigDecimal.valueOf(Math.max(0.0, config.getDouble("rtp.cost", 0.0)));
    }

    public ArrivalGraceSettings arrivalGrace() {
        return new ArrivalGraceSettings(
                Math.max(0, config.getInt("rtp.grace-seconds", 5)),
                config.getBoolean("rtp.grace-resistance", true),
                config.getBoolean("rtp.grace-slow-falling", true),
                config.getBoolean("rtp.grace-block-fall-damage", true));
    }

    public boolean biomeTargeting() {
        return config.getBoolean("rtp.biome-targeting", true);
    }

    public int biomeHotspotRegistrySize() {
        return Math.max(1, config.getInt("rtp.biome-hotspot-registry-size", 30));
    }

    public double biomeHotspotWeight() {
        return Math.max(0.0, Math.min(1.0, config.getDouble("rtp.biome-hotspot-weight", 0.7)));
    }

    public Set<String> rtpOnRespawnWorlds() {
        return Set.copyOf(config.getStringList("rtp.rtp-on-respawn", List.of()));
    }

    public boolean rtpOnFirstJoin() {
        return config.getBoolean("rtp.rtp-on-first-join", false);
    }
}
