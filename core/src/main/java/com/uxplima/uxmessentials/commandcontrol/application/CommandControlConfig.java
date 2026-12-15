package com.uxplima.uxmessentials.commandcontrol.application;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import com.uxplima.uxmessentials.commandcontrol.domain.ChannelHidePolicy;
import com.uxplima.uxmessentials.commandcontrol.domain.CommandControlMessageKey;
import com.uxplima.uxmessentials.commandcontrol.domain.CommandRateLimiter;
import com.uxplima.uxmessentials.commandcontrol.domain.HidePolicy;
import com.uxplima.uxmessentials.commandcontrol.domain.NamespaceBypassRule;
import com.uxplima.uxmessentials.commandcontrol.domain.RuleMode;
import com.uxplima.uxmessentials.commandcontrol.domain.RuleSet;
import com.uxplima.uxmessentials.commandcontrol.domain.SpamAction;
import com.uxplima.uxmessentials.commandcontrol.domain.WorldHidePolicies;
import com.uxplima.uxmessentials.commandcontrol.domain.WorldRuleSets;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public record CommandControlConfig(
        boolean enabled,
        RuleMode mode,
        boolean useUnknownCommandMessage,
        List<String> defaultCommands,
        Map<String, List<String>> groupCommands,
        boolean tabCompletionEnabled,
        boolean pluginHideEnabled,
        List<String> hiddenCommands,
        boolean denyListCommands,
        boolean blockNamespaceBypass,
        boolean spamEnabled,
        int spamMaxPerWindow,
        int spamWindowSeconds,
        SpamAction spamAction,
        boolean autoLowercaseBaseCommands,
        boolean channelHideEnabled,
        List<String> allowedChannels,
        Map<String, WorldOverride> worldOverrides,
        Map<String, List<String>> languageWords,
        List<String> hiddenWords) {

    private static final String DEFAULT_LIST_KEY = "default";

    private static final List<String> DEFAULT_HIDDEN_COMMANDS =
            List.of("plugins", "pl", "?", "help", "ver", "version", "about", "icanhasbukkit");

    private static final List<String> DEFAULT_ALLOWED_CHANNELS =
            List.of("minecraft:brand", "bungeecord:main", "velocity:main");

    public CommandControlConfig {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(defaultCommands, "defaultCommands");
        Objects.requireNonNull(groupCommands, "groupCommands");
        Objects.requireNonNull(hiddenCommands, "hiddenCommands");
        Objects.requireNonNull(spamAction, "spamAction");
        Objects.requireNonNull(allowedChannels, "allowedChannels");
        Objects.requireNonNull(worldOverrides, "worldOverrides");
        defaultCommands = List.copyOf(defaultCommands);
        hiddenCommands = List.copyOf(hiddenCommands);
        allowedChannels = List.copyOf(allowedChannels);
        groupCommands = copyGroups(groupCommands);
        worldOverrides = Map.copyOf(new LinkedHashMap<>(worldOverrides));
        languageWords = copyGroups(Objects.requireNonNull(languageWords, "languageWords"));
        hiddenWords = List.copyOf(Objects.requireNonNull(hiddenWords, "hiddenWords"));
    }

    public record WorldOverride(
            RuleMode mode,
            List<String> defaultCommands,
            Map<String, List<String>> groupCommands,
            boolean pluginHideEnabled,
            List<String> hiddenCommands) {

        public WorldOverride {
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(defaultCommands, "defaultCommands");
            Objects.requireNonNull(groupCommands, "groupCommands");
            Objects.requireNonNull(hiddenCommands, "hiddenCommands");
            defaultCommands = List.copyOf(defaultCommands);
            hiddenCommands = List.copyOf(hiddenCommands);
            groupCommands = copyGroups(groupCommands);
        }
    }

    public static CommandControlConfig from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        RuleMode mode = RuleMode.fromConfig(config.getString("mode", "blacklist"), RuleMode.BLACKLIST);
        List<String> defaults = config.getStringList("commands." + DEFAULT_LIST_KEY, List.of());
        Map<String, List<String>> groups = readGroups(config, "commands");
        boolean pluginHide = config.getBoolean("plugin-hide.enabled", true);
        List<String> hidden = config.getStringList("plugin-hide.hidden-commands", DEFAULT_HIDDEN_COMMANDS);
        Map<String, WorldOverride> worlds = readWorldOverrides(config, mode, defaults, pluginHide, hidden);
        return new CommandControlConfig(
                config.getBoolean("enabled", true),
                mode,
                config.getBoolean("use-unknown-command-message", true),
                defaults,
                groups,
                config.getBoolean("tab-completion.enabled", true),
                pluginHide,
                hidden,
                config.getBoolean("plugin-hide.deny-list-commands", true),
                config.getBoolean("block-namespace-bypass", true),
                config.getBoolean("command-spam.enabled", false),
                config.getInt("command-spam.max-per-window", 40),
                config.getInt("command-spam.window-seconds", 2),
                SpamAction.fromConfig(config.getString("command-spam.action", "block"), SpamAction.BLOCK),
                config.getBoolean("auto-lowercase-base-commands", true),
                config.getBoolean("plugin-channel-hide.enabled", false),
                config.getStringList("plugin-channel-hide.allowed-channels", DEFAULT_ALLOWED_CHANNELS),
                worlds,
                readLists(config, "tab-completion.languages"),
                config.getStringList("tab-completion.hidden", List.of()));
    }

    public CommandControlConfig withPluginCommands(Function<String, Collection<String>> commandsOf) {
        Objects.requireNonNull(commandsOf, "commandsOf");
        Map<String, WorldOverride> worlds = new LinkedHashMap<>();
        worldOverrides.forEach((world, override) -> worlds.put(
                world,
                new WorldOverride(
                        override.mode(),
                        PluginEntries.expand(override.defaultCommands(), commandsOf),
                        expandGroups(override.groupCommands(), commandsOf),
                        override.pluginHideEnabled(),
                        override.hiddenCommands())));
        return new CommandControlConfig(
                enabled,
                mode,
                useUnknownCommandMessage,
                PluginEntries.expand(defaultCommands, commandsOf),
                expandGroups(groupCommands, commandsOf),
                tabCompletionEnabled,
                pluginHideEnabled,
                hiddenCommands,
                denyListCommands,
                blockNamespaceBypass,
                spamEnabled,
                spamMaxPerWindow,
                spamWindowSeconds,
                spamAction,
                autoLowercaseBaseCommands,
                channelHideEnabled,
                allowedChannels,
                worlds,
                languageWords,
                hiddenWords);
    }

    private static Map<String, List<String>> expandGroups(
            Map<String, List<String>> groups, Function<String, Collection<String>> commandsOf) {
        Map<String, List<String>> expanded = new LinkedHashMap<>();
        groups.forEach((group, list) -> expanded.put(group, PluginEntries.expand(list, commandsOf)));
        return expanded;
    }

    public RuleSet toRuleSet(String bypassPermission) {
        return RuleSet.of(mode, defaultCommands, groupCommands, bypassPermission);
    }

    public WorldRuleSets toWorldRuleSets(String bypassPermission) {
        Map<String, RuleSet> byWorld = new LinkedHashMap<>();
        worldOverrides.forEach((world, override) -> byWorld.put(
                world,
                RuleSet.of(override.mode(), override.defaultCommands(), override.groupCommands(), bypassPermission)));
        return WorldRuleSets.of(toRuleSet(bypassPermission), byWorld);
    }

    public HidePolicy toHidePolicy(String viewPermission) {
        return HidePolicy.of(pluginHideEnabled, hiddenCommands, viewPermission);
    }

    public WorldHidePolicies toWorldHidePolicies(String viewPermission) {
        Map<String, HidePolicy> byWorld = new LinkedHashMap<>();
        worldOverrides.forEach((world, override) -> byWorld.put(
                world, HidePolicy.of(override.pluginHideEnabled(), override.hiddenCommands(), viewPermission)));
        return WorldHidePolicies.of(toHidePolicy(viewPermission), byWorld);
    }

    public NamespaceBypassRule toNamespaceRule(RuleSet rules) {
        return NamespaceBypassRule.of(rules, blockNamespaceBypass);
    }

    public CommandRateLimiter toRateLimiter() {
        return CommandRateLimiter.of(
                spamEnabled, Math.max(1, spamMaxPerWindow), Math.max(1, spamWindowSeconds), spamAction);
    }

    public ChannelHidePolicy toChannelHidePolicy() {
        return ChannelHidePolicy.of(channelHideEnabled, allowedChannels);
    }

    public LanguageWords toLanguageWords() {
        return LanguageWords.of(languageWords, hiddenWords);
    }

    public CommandControlMessageKey denyMessage() {
        return useUnknownCommandMessage
                ? CommandControlMessageKey.COMMANDCONTROL_UNKNOWN_COMMAND
                : CommandControlMessageKey.COMMANDCONTROL_NO_PERMISSION;
    }

    private static Map<String, List<String>> readGroups(ConfigStore config, String path) {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (String key : config.getKeys(path)) {
            if (!key.equalsIgnoreCase(DEFAULT_LIST_KEY)) {
                groups.put(key, config.getStringList(path + "." + key, List.of()));
            }
        }
        return groups;
    }

    private static Map<String, List<String>> readLists(ConfigStore config, String path) {
        Map<String, List<String>> lists = new LinkedHashMap<>();
        for (String key : config.getKeys(path)) {
            lists.put(key, config.getStringList(path + "." + key, List.of()));
        }
        return lists;
    }

    private static Map<String, WorldOverride> readWorldOverrides(
            ConfigStore config,
            RuleMode baseMode,
            List<String> baseDefaults,
            boolean basePluginHide,
            List<String> baseHidden) {
        Map<String, WorldOverride> worlds = new LinkedHashMap<>();
        for (String world : config.getKeys("worlds")) {
            String root = "worlds." + world;
            worlds.put(
                    world,
                    new WorldOverride(
                            RuleMode.fromConfig(config.getString(root + ".mode", ""), baseMode),
                            config.getStringList(root + ".commands." + DEFAULT_LIST_KEY, baseDefaults),
                            readGroups(config, root + ".commands"),
                            config.getBoolean(root + ".plugin-hide.enabled", basePluginHide),
                            config.getStringList(root + ".plugin-hide.hidden-commands", baseHidden)));
        }
        return worlds;
    }

    private static Map<String, List<String>> copyGroups(Map<String, List<String>> groups) {
        Map<String, List<String>> copied = new LinkedHashMap<>();
        groups.forEach((group, list) -> copied.put(group, List.copyOf(list)));
        return Map.copyOf(copied);
    }
}
