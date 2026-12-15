package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.currency.Currencies;
import com.uxplima.uxmessentials.shared.adapter.outbound.hooks.PermissionQuery;
import com.uxplima.uxmessentials.shared.application.port.ClientProtocol;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.hook.region.WorldGuardReflection;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.Nullable;

public final class IntegrationConditions {

    private IntegrationConditions() {}

    public static void register(
            MenuBindings bindings,
            PermissionQuery permissions,
            Currencies currencies,
            Cooldowns cooldowns,
            ClientProtocol protocol,
            Server server,
            Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(cooldowns, "cooldowns");
        Objects.requireNonNull(protocol, "protocol");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(log, "log");
        registerGroup(bindings, permissions, log);
        registerPoints(bindings, currencies, log);
        registerWeather(bindings, server, log);
        registerCooldown(bindings, cooldowns, log);
        registerJob(bindings, server, log);
        registerRegion(bindings, server, log);
        registerClientVersion(bindings, protocol, log);
        registerMcMmo(bindings, server, log);
    }

    private static void registerGroup(MenuBindings bindings, PermissionQuery permissions, Logger log) {
        BiPredicate<MenuContext, Map<String, String>> gate =
                closed("has-group", log, (ctx, args) -> hasGroup(ctx, args, permissions));
        bindings.condition("has-group", gate);
        bindings.condition("luckperm-group", gate);
        bindings.condition("group", gate);
    }

    private static void registerPoints(MenuBindings bindings, Currencies currencies, Logger log) {
        bindings.condition("has-points", closed("has-points", log, (ctx, args) -> hasPoints(ctx, args, currencies)));
    }

    private static void registerWeather(MenuBindings bindings, Server server, Logger log) {
        bindings.condition("weather", closed("weather", log, (ctx, args) -> weather(ctx, args, server)));
    }

    private static void registerCooldown(MenuBindings bindings, Cooldowns cooldowns, Logger log) {
        bindings.condition("cooldown", closed("cooldown", log, (ctx, args) -> cooldownReady(ctx, args, cooldowns)));
        bindings.action("set-cooldown", safe("set-cooldown", log, ctx -> setCooldown(ctx, cooldowns)));
    }

    private static void registerClientVersion(MenuBindings bindings, ClientProtocol protocol, Logger log) {
        BiPredicate<MenuContext, Map<String, String>> gate =
                closed("client-version", log, (ctx, args) -> clientVersion(ctx, args, protocol));
        bindings.condition("client-version", gate);
        bindings.condition("protocol", gate);
    }

    private static void registerJob(MenuBindings bindings, Server server, Logger log) {
        JobsIntegration jobs = new JobsIntegration(server, log);
        bindings.condition("job", closed("job", log, (ctx, args) -> job(ctx, args, jobs, server)));
    }

    private static void registerRegion(MenuBindings bindings, Server server, Logger log) {
        WorldGuardRegions regions = new WorldGuardRegions(server, log);
        BiPredicate<MenuContext, Map<String, String>> gate =
                closed("worldguard-region", log, (ctx, args) -> region(ctx, args, regions, server));
        bindings.condition("worldguard-region", gate);
        bindings.condition("wg-region", gate);
        bindings.condition("region", gate);
    }

    private static void registerMcMmo(MenuBindings bindings, Server server, Logger log) {
        McMmoIntegration mcmmo = new McMmoIntegration(server, log);
        bindings.condition(
                "mcmmo-level", closed("mcmmo-level", log, (ctx, args) -> mcmmoLevel(ctx, args, mcmmo, server)));
        bindings.condition(
                "mcmmo-power", closed("mcmmo-power", log, (ctx, args) -> mcmmoPower(ctx, args, mcmmo, server)));
    }

    private static BiPredicate<MenuContext, Map<String, String>> closed(
            String condition, Logger log, BiPredicate<MenuContext, Map<String, String>> body) {
        return (ctx, args) -> {
            try {
                return body.test(ctx, args);
            } catch (RuntimeException failure) {
                log.warn("event=menu_integration_condition_failed condition={} value={}", condition, value(args));
                return false;
            }
        };
    }

    private static Consumer<MenuActionContext> safe(String action, Logger log, Consumer<MenuActionContext> body) {
        return ctx -> {
            try {
                body.accept(ctx);
            } catch (RuntimeException failure) {
                log.warn("event=menu_integration_action_failed action={} value={}", action, ctx.arg());
            }
        };
    }

    private static boolean hasGroup(MenuContext ctx, Map<String, String> args, PermissionQuery permissions) {
        String group = value(args).strip();
        return !group.isEmpty() && permissions.inGroup(ctx.viewer().getUniqueId(), group);
    }

    private static boolean hasPoints(MenuContext ctx, Map<String, String> args, Currencies currencies) {
        OptionalDouble amount = parseNumber(value(args));
        return amount.isPresent()
                && currencies.resolve("playerpoints").has(ctx.viewer().getUniqueId(), amount.getAsDouble());
    }

    private static boolean clientVersion(MenuContext ctx, Map<String, String> args, ClientProtocol protocol) {
        OptionalDouble required = parseNumber(value(args));
        if (required.isEmpty()) {
            return false;
        }
        int actual = protocol.protocolVersion(BukkitRefs.toRef(ctx.viewer()));
        return actual == ClientProtocol.UNKNOWN || actual >= required.getAsDouble();
    }

    private static boolean weather(MenuContext ctx, Map<String, String> args, Server server) {
        Player player = viewer(ctx, server);
        if (player == null) {
            return false;
        }
        World world = player.getWorld();
        return switch (value(args).strip().toLowerCase(Locale.ROOT)) {
            case "thunder" -> world.isThundering();
            case "rain" -> world.hasStorm() && !world.isThundering();
            case "clear" -> !world.hasStorm() && !world.isThundering();
            default -> false;
        };
    }

    private static boolean cooldownReady(MenuContext ctx, Map<String, String> args, Cooldowns cooldowns) {
        String label = firstToken(value(args));
        return !label.isEmpty()
                && cooldowns.checkLabel(BukkitRefs.toRef(ctx.viewer()), label).isOk();
    }

    private static void setCooldown(MenuActionContext ctx, Cooldowns cooldowns) {
        String label = firstToken(ctx.arg());
        if (!label.isEmpty()) {
            cooldowns.stampLabel(BukkitRefs.toRef(ctx.viewer()), label);
        }
    }

    private static boolean job(MenuContext ctx, Map<String, String> args, JobsIntegration jobs, Server server) {
        Player player = viewer(ctx, server);
        return player != null && jobs.inJob(player, value(args).strip());
    }

    private static boolean region(MenuContext ctx, Map<String, String> args, WorldGuardRegions regions, Server server) {
        Player player = viewer(ctx, server);
        return player != null && regions.inRegion(player, value(args).strip());
    }

    private static boolean mcmmoLevel(
            MenuContext ctx, Map<String, String> args, McMmoIntegration mcmmo, Server server) {
        String[] parts = value(args).strip().split("[:\\s]+", 2);
        if (parts.length < 2) {
            return false;
        }
        OptionalDouble required = parseNumber(parts[1]);
        Player player = viewer(ctx, server);
        return player != null
                && required.isPresent()
                && atLeast(mcmmo.skillLevel(player, parts[0]), required.getAsDouble());
    }

    private static boolean mcmmoPower(
            MenuContext ctx, Map<String, String> args, McMmoIntegration mcmmo, Server server) {
        OptionalDouble required = parseNumber(value(args));
        Player player = viewer(ctx, server);
        return player != null && required.isPresent() && atLeast(mcmmo.powerLevel(player), required.getAsDouble());
    }

    private static @Nullable Player viewer(MenuContext ctx, Server server) {
        return server.getPlayer(ctx.viewer().getUniqueId());
    }

    private static String value(Map<String, String> args) {
        return args.getOrDefault("value", "");
    }

    private static String firstToken(String value) {
        String stripped = value.strip();
        return stripped.isEmpty() ? "" : stripped.split("\\s+", 2)[0];
    }

    private static boolean atLeast(OptionalInt actual, double required) {
        return actual.isPresent() && actual.getAsInt() >= required;
    }

    private static OptionalDouble parseNumber(String token) {
        try {
            return OptionalDouble.of(Double.parseDouble(token.strip()));
        } catch (NumberFormatException notNumeric) {
            return OptionalDouble.empty();
        }
    }

    private static @Nullable Object invokeSingleArg(Object target, String method, Object arg)
            throws ReflectiveOperationException {
        for (Method candidate : target.getClass().getMethods()) {
            if (candidate.getName().equals(method)
                    && candidate.getParameterCount() == 1
                    && candidate.getParameterTypes()[0].isInstance(arg)) {
                return candidate.invoke(target, arg);
            }
        }
        throw new NoSuchMethodException(target.getClass().getName() + "#" + method);
    }

    private static final class JobsIntegration {

        private final Server server;
        private final Logger log;
        private final AtomicBoolean warned = new AtomicBoolean();

        JobsIntegration(Server server, Logger log) {
            this.server = server;
            this.log = log;
        }

        boolean inJob(Player player, String jobName) {
            if (jobName.isBlank() || !server.getPluginManager().isPluginEnabled("Jobs")) {
                return false;
            }
            try {
                return lookup(player, jobName);
            } catch (ReflectiveOperationException | RuntimeException failure) {
                degrade(failure);
                return false;
            }
        }

        private boolean lookup(Player player, String jobName) throws ReflectiveOperationException {
            Class<?> jobsApi = Class.forName("com.gamingmesh.jobs.Jobs");
            Object job = jobsApi.getMethod("getJob", String.class).invoke(null, jobName);
            if (job == null) {
                return false;
            }
            Object manager = jobsApi.getMethod("getPlayerManager").invoke(null);
            if (manager == null) {
                return false;
            }
            Object jobsPlayer = invokeSingleArg(manager, "getJobsPlayer", player.getUniqueId());
            Object inJob = jobsPlayer == null ? null : invokeSingleArg(jobsPlayer, "isInJob", job);
            return inJob instanceof Boolean flag && flag;
        }

        private void degrade(Exception failure) {
            if (warned.compareAndSet(false, true)) {
                log.warn(
                        "event=menu_integration_reflection_failed integration={} reason={}",
                        "Jobs",
                        failure.toString());
            }
        }
    }

    private static final class WorldGuardRegions {

        private final Server server;
        private final Logger log;
        private final AtomicBoolean warned = new AtomicBoolean();

        WorldGuardRegions(Server server, Logger log) {
            this.server = server;
            this.log = log;
        }

        boolean inRegion(Player player, String regionId) {
            if (regionId.isBlank() || !WorldGuardReflection.isEnabled(server)) {
                return false;
            }
            try {
                return contains(player, regionId);
            } catch (ReflectiveOperationException | RuntimeException failure) {
                degrade(failure);
                return false;
            }
        }

        private boolean contains(Player player, String regionId) throws ReflectiveOperationException {
            Location location = player.getLocation();
            if (location == null) {
                return false;
            }
            Object applicable = WorldGuardReflection.applicableRegions(
                    WorldGuardReflection.createQuery(), WorldGuardReflection.adapt(location));
            if (applicable == null) {
                return false;
            }
            Object regions = applicable.getClass().getMethod("getRegions").invoke(applicable);
            if (!(regions instanceof Iterable<?> iterable)) {
                return false;
            }
            for (Object protectedRegion : iterable) {
                Object id = protectedRegion.getClass().getMethod("getId").invoke(protectedRegion);
                if (regionId.equalsIgnoreCase(String.valueOf(id))) {
                    return true;
                }
            }
            return false;
        }

        private void degrade(Exception failure) {
            if (warned.compareAndSet(false, true)) {
                log.warn(
                        "event=menu_integration_reflection_failed integration={} reason={}",
                        "WorldGuard",
                        failure.toString());
            }
        }
    }
}
