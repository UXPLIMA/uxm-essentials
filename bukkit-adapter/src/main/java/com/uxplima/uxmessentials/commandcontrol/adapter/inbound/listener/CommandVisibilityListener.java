package com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerCommandSendEvent;

import com.destroystokyo.paper.event.brigadier.AsyncPlayerSendCommandsEvent;
import com.destroystokyo.paper.event.brigadier.AsyncPlayerSendSuggestionsEvent;
import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.uxplima.uxmessentials.commandcontrol.adapter.CommandControlState;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.BukkitPlayerFacts;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.CommandPermissionView;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.CommandTreePruner;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.PlayerGroupSource;
import com.uxplima.uxmessentials.commandcontrol.application.LanguageWords;
import com.uxplima.uxmessentials.commandcontrol.domain.CommandControlMessageKey;
import com.uxplima.uxmessentials.commandcontrol.domain.HidePolicy;
import com.uxplima.uxmessentials.commandcontrol.domain.PlayerFacts;
import com.uxplima.uxmessentials.commandcontrol.domain.RuleSet;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class CommandVisibilityListener implements Listener {

    private final CommandControlState state;
    private final PlayerGroupSource groups;
    private final CommandPermissionView permissions;
    private final String bypassPermission;
    private final Messages messages;
    private final MessageSink sink;
    private final Function<UUID, Locale> languages;

    public CommandVisibilityListener(
            CommandControlState state,
            PlayerGroupSource groups,
            CommandPermissionView permissions,
            String bypassPermission,
            Messages messages,
            MessageSink sink,
            Function<UUID, Locale> languages) {
        this.state = Objects.requireNonNull(state, "state");
        this.groups = Objects.requireNonNull(groups, "groups");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        if (bypassPermission == null || bypassPermission.isBlank()) {
            throw new IllegalArgumentException("bypassPermission must be non-blank");
        }
        this.bypassPermission = bypassPermission;
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.languages = Objects.requireNonNull(languages, "languages");
    }

    @EventHandler
    public void onCommandSend(PlayerCommandSendEvent event) {
        Player player = event.getPlayer();
        CommandControlState.Snapshot rulesInForce = state.current();
        LanguageWords languageWords = rulesInForce.languageWords();
        if (!languageWords.isEmpty()) {
            Locale reads = languages.apply(player.getUniqueId());
            event.getCommands().removeIf(label -> languageWords.hiddenFor(label, reads));
        }
        boolean tabCompletion = rulesInForce.config().tabCompletionEnabled();
        RuleSet rules = rulesInForce.worldRules().forWorld(worldName(player));
        HidePolicy hidePolicy = rulesInForce.worldHidePolicies().forWorld(worldName(player));
        if (!tabActive(tabCompletion, rules) && !hidePolicy.isActive()) {
            return;
        }
        if (player.hasPermission(bypassPermission)) {
            return;
        }
        PlayerFacts facts = new BukkitPlayerFacts(player, groups);
        event.getCommands()
                .removeIf(label -> shouldScrubFromList(
                        tabCompletion, rulesInForce.blockNamespaceBypass(), rules, hidePolicy, label, player, facts));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTabComplete(AsyncTabCompleteEvent event) {
        if (!(event.getSender() instanceof Player player) || !event.isCommand()) {
            return;
        }
        String buffer = event.getBuffer();
        if (buffer.indexOf(' ') < 0) {
            return;
        }
        Filter filter = filterFor(player);
        if (filter == null) {
            return;
        }
        if (filter.hidesCommand(buffer)) {
            event.setCompletions(List.of());
            return;
        }
        String typed = buffer.substring(0, buffer.lastIndexOf(' ') + 1);
        List<AsyncTabCompleteEvent.Completion> offered = event.completions();
        List<AsyncTabCompleteEvent.Completion> kept = offered.stream()
                .filter(completion -> filter.shows(typed + completion.suggestion()))
                .toList();
        if (kept.size() != offered.size()) {
            event.completions(kept);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSendSuggestions(AsyncPlayerSendSuggestionsEvent event) {
        String buffer = event.getBuffer();
        if (buffer.indexOf(' ') < 0) {
            return;
        }
        Filter filter = filterFor(event.getPlayer());
        if (filter == null) {
            return;
        }
        if (filter.hidesCommand(buffer)) {
            event.setCancelled(true);
            return;
        }
        Suggestions offered = event.getSuggestions();
        List<Suggestion> kept = offered.getList().stream()
                .filter(suggestion -> filter.shows(
                        buffer.substring(0, Math.min(suggestion.getRange().getStart(), buffer.length()))
                                + suggestion.getText()))
                .toList();
        if (kept.size() != offered.getList().size()) {
            event.setSuggestions(new Suggestions(offered.getRange(), kept));
        }
    }

    @EventHandler
    public void onSendCommandTree(AsyncPlayerSendCommandsEvent<?> event) {
        if (!event.isAsynchronous() && event.hasFiredAsync()) {
            return;
        }
        Filter filter = filterFor(event.getPlayer());
        if (filter == null || !filter.tabActive()) {
            return;
        }
        CommandTreePruner.prune(event.getCommandNode(), filter::namesArguments, filter::shows);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        CommandControlState.Snapshot rulesInForce = state.current();
        if (!rulesInForce.config().denyListCommands()) {
            return;
        }
        Player player = event.getPlayer();
        HidePolicy hidePolicy = rulesInForce.worldHidePolicies().forWorld(worldName(player));
        if (!hidePolicy.isActive()) {
            return;
        }
        if (player.hasPermission(bypassPermission)) {
            return;
        }
        PlayerFacts facts = new BukkitPlayerFacts(player, groups);
        if (!hidePolicy.shouldHide(commandRoot(event.getMessage()), facts)) {
            return;
        }
        event.setCancelled(true);
        PlayerRef who = BukkitRefs.toRef(player);
        sink.deliver(who, messages.resolve(who, CommandControlMessageKey.COMMANDCONTROL_PLUGIN_HIDDEN, Map.of()));
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        CommandControlState.Snapshot rulesInForce = state.current();
        if (rulesInForce.worldRules().hasWorldOverrides()
                || rulesInForce.worldHidePolicies().hasWorldOverrides()) {
            event.getPlayer().updateCommands();
        }
    }

    private boolean shouldScrubFromList(
            boolean tabCompletion,
            boolean foldNamespace,
            RuleSet rules,
            HidePolicy hidePolicy,
            String label,
            Player player,
            PlayerFacts facts) {
        if (hidePolicy.shouldHide(label, facts)) {
            return true;
        }
        if (!tabActive(tabCompletion, rules)) {
            return false;
        }
        return !rules.visible(label, facts, foldNamespace) || !permissions.canSee(player, label);
    }

    private @Nullable Filter filterFor(Player player) {
        CommandControlState.Snapshot rulesInForce = state.current();
        boolean tabCompletion = rulesInForce.config().tabCompletionEnabled();
        RuleSet rules = rulesInForce.worldRules().forWorld(worldName(player));
        HidePolicy hidePolicy = rulesInForce.worldHidePolicies().forWorld(worldName(player));
        boolean tabActive = tabActive(tabCompletion, rules);
        if (!tabActive && !hidePolicy.isActive()) {
            return null;
        }
        if (player.hasPermission(bypassPermission)) {
            return null;
        }
        return new Filter(
                rules,
                hidePolicy,
                tabActive,
                rulesInForce.blockNamespaceBypass(),
                new BukkitPlayerFacts(player, groups));
    }

    private record Filter(
            RuleSet rules, HidePolicy hidePolicy, boolean tabActive, boolean foldNamespace, PlayerFacts facts) {

        boolean hidesCommand(String buffer) {
            String root = commandRoot(buffer);
            return hidePolicy.shouldHide(root, facts) || (tabActive && !rules.visible(root, facts, foldNamespace));
        }

        boolean shows(String command) {
            return !tabActive || rules.visible(command, facts, foldNamespace);
        }

        boolean namesArguments(String root) {
            return rules.namesArgumentsOf(root, facts, foldNamespace);
        }
    }

    private static boolean tabActive(boolean tabCompletion, RuleSet rules) {
        return tabCompletion && !rules.isInert();
    }

    private static @Nullable String worldName(Player player) {
        World world = player.getWorld();
        return world == null ? null : world.getName();
    }

    private static String commandRoot(String raw) {
        String body = raw.startsWith("/") ? raw.substring(1) : raw;
        int space = body.indexOf(' ');
        String label = space < 0 ? body : body.substring(0, space);
        return label.toLowerCase(Locale.ROOT);
    }
}
