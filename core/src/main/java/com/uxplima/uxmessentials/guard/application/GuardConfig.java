package com.uxplima.uxmessentials.guard.application;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.guard.domain.ActionId;
import com.uxplima.uxmessentials.guard.domain.BehaviourKey;
import com.uxplima.uxmessentials.guard.domain.Behaviours;
import com.uxplima.uxmessentials.guard.domain.Effect;
import com.uxplima.uxmessentials.guard.domain.RoleName;
import com.uxplima.uxmessentials.guard.domain.Rule;
import com.uxplima.uxmessentials.guard.domain.Target;
import com.uxplima.uxmessentials.guard.domain.Template;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.domain.LocalServer;
import com.uxplima.uxmessentials.shared.domain.ServerScope;

public record GuardConfig(
        boolean enabled,
        ServerScope serverScope,
        List<String> sharedSets,
        ServerScope newRegionScope,
        Duration pollInterval,
        String denyChannel,
        Duration denyCooldown,
        Duration bypassReminder,
        String displayMode,
        Duration displayDuration,
        int displayRange,
        int movementCheckTicks,
        Alerts alerts,
        DenialLog denialLog,
        int backupsKept,
        List<RoleName> extraRoles,
        Map<String, Template> templates,
        Map<String, WorldDefaults> worlds,
        boolean rgAlias,
        int claimDistance) {

    public GuardConfig {
        Objects.requireNonNull(serverScope, "serverScope");
        sharedSets = List.copyOf(sharedSets);
        Objects.requireNonNull(newRegionScope, "newRegionScope");
        extraRoles = List.copyOf(extraRoles);
        templates = Map.copyOf(templates);
        worlds = Map.copyOf(worlds);
    }

    public record Alerts(boolean enabled, int threshold, Duration window, Duration cooldown, boolean discord) {}

    public record DenialLog(boolean enabled, int keepDays) {}

    public record WorldDefaults(boolean highFrequency, List<Rule> rules, Behaviours behaviours) {
        public WorldDefaults {
            rules = List.copyOf(rules);
        }

        static final WorldDefaults NONE = new WorldDefaults(true, List.of(), Behaviours.empty());
    }

    public WorldDefaults world(String world) {
        WorldDefaults own = worlds.get(world);
        if (own != null) {
            return own;
        }
        return worlds.getOrDefault("default", WorldDefaults.NONE);
    }

    public List<ServerScope> loadedScopes() {
        return new LocalServer(serverScope.name(), sharedSets).loadedScopes();
    }

    public static GuardConfig from(ConfigStore config, String serverId, Consumer<String> problems) {
        Objects.requireNonNull(config, "config");
        ServerScope server = ServerScope.server(serverId);
        List<String> sets = config.getStringList("network.shared-sets", List.of()).stream()
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
        String written = config.getString("network.new-region-scope", "server").strip();
        String scopeName = written.startsWith("set:") ? written.substring(4) : written;
        ServerScope newScope =
                scopeName.equalsIgnoreCase("server") || !sets.contains(scopeName) ? server : ServerScope.set(scopeName);
        if (!scopeName.equalsIgnoreCase("server") && !sets.contains(scopeName)) {
            problems.accept("network.new-region-scope names a set this server does not load: " + written);
        }
        String channel =
                config.getString("deny-message.channel", "actionbar").strip().toLowerCase(Locale.ROOT);
        if (!channel.equals("actionbar") && !channel.equals("chat")) {
            problems.accept("deny-message.channel must be actionbar or chat: " + channel);
            channel = "actionbar";
        }
        String mode = config.getString("display.mode", "lines").strip().toLowerCase(Locale.ROOT);
        if (!mode.equals("lines") && !mode.equals("particles")) {
            problems.accept("display.mode must be lines or particles: " + mode);
            mode = "lines";
        }
        List<RoleName> roles = new ArrayList<>();
        for (String raw : config.getStringList("roles.extra", List.of())) {
            try {
                RoleName role = RoleName.of(raw);
                if (!RoleName.BUILT_IN.contains(role)) {
                    roles.add(role);
                }
            } catch (IllegalArgumentException invalid) {
                problems.accept("roles.extra: not a role name: " + raw);
            }
        }
        Map<String, Template> templates = new LinkedHashMap<>();
        for (String name : config.getKeys("templates")) {
            String base = "templates." + name;
            templates.put(
                    name.toLowerCase(Locale.ROOT),
                    new Template(
                            name,
                            rules(config.getStringList(base + ".rules", List.of()), base + ".rules", problems),
                            behaviours(
                                    config.getStringList(base + ".behaviours", List.of()),
                                    base + ".behaviours",
                                    problems)));
        }
        Map<String, WorldDefaults> worlds = new LinkedHashMap<>();
        for (String name : config.getKeys("worlds")) {
            String base = "worlds." + name;
            worlds.put(
                    name,
                    new WorldDefaults(
                            config.getBoolean(base + ".high-frequency", true),
                            rules(config.getStringList(base + ".rules", List.of()), base + ".rules", problems),
                            behaviours(
                                    config.getStringList(base + ".behaviours", List.of()),
                                    base + ".behaviours",
                                    problems)));
        }
        return new GuardConfig(
                config.getBoolean("enabled", true),
                server,
                sets,
                newScope,
                Duration.ofSeconds(Math.max(2, config.getInt("network.poll-seconds", 10))),
                channel,
                Duration.ofMillis(Math.max(0, config.getInt("deny-message.cooldown-ms", 1500))),
                Duration.ofSeconds(Math.max(5, config.getInt("bypass.reminder-seconds", 30))),
                mode,
                Duration.ofSeconds(Math.max(1, config.getInt("display.seconds", 20))),
                Math.max(8, config.getInt("display.range", 64)),
                Math.max(1, config.getInt("movement.check-ticks", 10)),
                new Alerts(
                        config.getBoolean("alerts.enabled", true),
                        Math.max(1, config.getInt("alerts.threshold", 8)),
                        Duration.ofSeconds(Math.max(1, config.getInt("alerts.window-seconds", 20))),
                        Duration.ofSeconds(Math.max(1, config.getInt("alerts.cooldown-seconds", 60))),
                        config.getBoolean("alerts.discord", true)),
                new DenialLog(config.getBoolean("log.enabled", false), Math.max(1, config.getInt("log.keep-days", 14))),
                Math.max(1, config.getInt("backups.keep", 10)),
                roles,
                templates,
                worlds,
                config.getBoolean("commands.rg-alias", false),
                Math.max(0, config.getInt("claims.guard-distance", 16)));
    }

    public static List<Rule> rules(List<String> lines, String where, Consumer<String> problems) {
        List<Rule> rules = new ArrayList<>();
        for (String line : lines) {
            parseRule(line).ifPresentOrElse(rules::add, () -> problems.accept(where + ": not a rule: " + line));
        }
        return rules;
    }

    public static Optional<Rule> parseRule(String line) {
        String text = line.strip();
        int first = text.indexOf(' ');
        int last = text.lastIndexOf(' ');
        if (first < 0 || last <= first) {
            return Optional.empty();
        }
        try {
            ActionId action = ActionId.of(text.substring(0, first));
            Optional<Target> target = Target.parse(text.substring(first + 1, last));
            Optional<Effect> effect = Effect.parse(text.substring(last + 1));
            if (target.isEmpty() || effect.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(new Rule(action, target.get(), effect.get()));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    public static Behaviours behaviours(List<String> lines, String where, Consumer<String> problems) {
        Map<BehaviourKey, String> values = new EnumMap<>(BehaviourKey.class);
        for (String line : lines) {
            int eq = line.indexOf('=');
            Optional<BehaviourKey> key = eq < 0 ? Optional.empty() : BehaviourKey.parse(line.substring(0, eq));
            Optional<String> value = key.flatMap(k -> k.normalise(line.substring(eq + 1)));
            if (key.isEmpty() || value.isEmpty()) {
                problems.accept(where + ": not a behaviour: " + line);
                continue;
            }
            values.put(key.get(), value.get());
        }
        return Behaviours.of(values);
    }
}
