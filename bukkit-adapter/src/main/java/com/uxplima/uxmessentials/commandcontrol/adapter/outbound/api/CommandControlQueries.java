package com.uxplima.uxmessentials.commandcontrol.adapter.outbound.api;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.api.query.UxmCommandControlQuery;
import com.uxplima.uxmessentials.api.view.UxmCommandCheck;
import com.uxplima.uxmessentials.api.view.UxmCommandRule;
import com.uxplima.uxmessentials.commandcontrol.adapter.CommandControlState;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.BukkitPlayerFacts;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.PlayerGroupSource;
import com.uxplima.uxmessentials.commandcontrol.domain.PlayerFacts;
import com.uxplima.uxmessentials.commandcontrol.domain.RuleMode;
import com.uxplima.uxmessentials.commandcontrol.domain.RuleSet;
import com.uxplima.uxmessentials.commandcontrol.domain.RuleVerdict;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.ApiValues;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.AsyncQueries;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class CommandControlQueries implements UxmCommandControlQuery {

    private final CommandControlState state;
    private final PlayerGroupSource groups;
    private final PlayerLookup players;
    private final Scheduler scheduler;

    public CommandControlQueries(
            CommandControlState state, PlayerGroupSource groups, PlayerLookup players, Scheduler scheduler) {
        this.state = Objects.requireNonNull(state, "state");
        this.groups = Objects.requireNonNull(groups, "groups");
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public CompletableFuture<Optional<UxmCommandCheck>> check(UUID playerId, String command) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(command, "command");
        PlayerRef who = ApiValues.subject(players, playerId);
        return AsyncQueries.onPlayer(scheduler, who, () -> checkNow(playerId, command), Optional.empty());
    }

    @Override
    public CompletableFuture<Boolean> isBlocked(UUID playerId, String command) {
        return check(playerId, command)
                .thenApply(answer -> answer.map(UxmCommandCheck::blocked).orElse(false));
    }

    private Optional<UxmCommandCheck> checkNow(UUID playerId, String command) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) {
            return Optional.empty();
        }
        String world = worldName(player);
        CommandControlState.Snapshot rulesInForce = state.current();
        RuleSet rules = rulesInForce.worldRules().forWorld(world);
        PlayerFacts facts = new BukkitPlayerFacts(player, groups);
        RuleVerdict verdict = rules.explain(command, facts, rulesInForce.blockNamespaceBypass());
        Optional<String> deciding =
                rulesInForce.worldRules().hasOverrideFor(world) ? Optional.ofNullable(world) : Optional.empty();
        return Optional.of(new UxmCommandCheck(
                verdict.commandRoot(), verdict.allowed(), rule(verdict), verdict.group(), deciding));
    }

    private static UxmCommandRule rule(RuleVerdict verdict) {
        return switch (verdict.reason()) {
            case BYPASS -> UxmCommandRule.BYPASS;
            case LISTED ->
                verdict.mode() == RuleMode.WHITELIST ? UxmCommandRule.WHITELISTED : UxmCommandRule.BLACKLISTED;
            case UNLISTED ->
                verdict.mode() == RuleMode.WHITELIST ? UxmCommandRule.NOT_WHITELISTED : UxmCommandRule.NOT_BLACKLISTED;
        };
    }

    private static @Nullable String worldName(Player player) {
        World world = player.getWorld();
        return world == null ? null : world.getName();
    }
}
