package com.uxplima.uxmessentials.commandcontrol.adapter;

import java.util.Collection;
import java.util.Objects;
import java.util.function.Function;

import com.uxplima.uxmessentials.commandcontrol.application.CommandControlConfig;
import com.uxplima.uxmessentials.commandcontrol.application.LanguageWords;
import com.uxplima.uxmessentials.commandcontrol.domain.CommandRateLimiter;
import com.uxplima.uxmessentials.commandcontrol.domain.WorldHidePolicies;
import com.uxplima.uxmessentials.commandcontrol.domain.WorldRuleSets;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandControlState {

    private final Function<String, Collection<String>> pluginCommands;
    private volatile Snapshot current;

    private CommandControlState(Function<String, Collection<String>> pluginCommands, Snapshot first) {
        this.pluginCommands = pluginCommands;
        this.current = first;
    }

    public static CommandControlState of(
            CommandControlConfig config, Function<String, Collection<String>> pluginCommands) {
        Objects.requireNonNull(pluginCommands, "pluginCommands");
        return new CommandControlState(pluginCommands, Snapshot.of(config, pluginCommands));
    }

    public Snapshot current() {
        return current;
    }

    public void replace(CommandControlConfig config) {
        current = Snapshot.of(config, pluginCommands);
    }

    public void refresh() {
        replace(current.config());
    }

    public record Snapshot(
            CommandControlConfig config,
            WorldRuleSets worldRules,
            WorldHidePolicies worldHidePolicies,
            LanguageWords languageWords,
            CommandRateLimiter rateLimiter) {

        public Snapshot {
            Objects.requireNonNull(config, "config");
            Objects.requireNonNull(worldRules, "worldRules");
            Objects.requireNonNull(worldHidePolicies, "worldHidePolicies");
            Objects.requireNonNull(languageWords, "languageWords");
            Objects.requireNonNull(rateLimiter, "rateLimiter");
        }

        static Snapshot of(CommandControlConfig config, Function<String, Collection<String>> pluginCommands) {
            CommandControlConfig opened = config.withPluginCommands(pluginCommands);
            return new Snapshot(
                    config,
                    opened.toWorldRuleSets(CommandControlWiring.BYPASS_PERMISSION),
                    config.toWorldHidePolicies(CommandControlWiring.VIEW_PERMISSION),
                    config.toLanguageWords(),
                    config.toRateLimiter());
        }

        public boolean blockNamespaceBypass() {
            return config.blockNamespaceBypass();
        }
    }
}
