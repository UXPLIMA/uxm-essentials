package com.uxplima.uxmessentials.vote.application;

import static java.util.stream.Collectors.toUnmodifiableSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.uxplima.uxmessentials.vote.domain.reward.MilestoneReward;
import com.uxplima.uxmessentials.vote.domain.reward.RewardCatalog;
import com.uxplima.uxmessentials.vote.domain.reward.RewardGrant;
import com.uxplima.uxmessentials.vote.domain.reward.RewardSpec;
import com.uxplima.uxmessentials.vote.domain.reward.StreakReward;

public final class RewardEngine {

    private final RewardCatalog catalog;
    private final Set<String> disabledWorlds;

    public RewardEngine(RewardCatalog catalog, Set<String> disabledWorlds) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(disabledWorlds, "disabledWorlds");
        this.disabledWorlds =
                disabledWorlds.stream().map(s -> s.toLowerCase(Locale.ROOT)).collect(toUnmodifiableSet());
    }

    public List<RewardGrant> resolve(RewardContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        if (!ctx.worldName().isBlank()
                && disabledWorlds.contains(ctx.worldName().toLowerCase(Locale.ROOT))) {
            return List.of();
        }
        List<RewardGrant> grants = new ArrayList<>();
        for (RewardSpec spec : candidates(ctx)) {
            if (passesAllGates(spec, ctx)) {
                grants.add(RewardGrant.of(spec));
            }
        }
        return grants;
    }

    private List<RewardSpec> candidates(RewardContext ctx) {
        long alltime = ctx.totalsAfter().alltime();
        List<RewardSpec> candidates = new ArrayList<>(catalog.perVote());
        candidates.addAll(catalog.forSite(ctx.service()));
        if (alltime == 1) {
            candidates.addAll(catalog.firstVote());
        }
        for (MilestoneReward milestone : catalog.milestones()) {
            if (milestone.matches(alltime)) {
                candidates.add(milestone.reward());
            }
        }
        if (ctx.streakAdvanced()) {
            long streak = ctx.totalsAfter().currentStreak();
            for (StreakReward streakReward : catalog.streaks()) {
                if (streakReward.matches(streak)) {
                    candidates.add(streakReward.reward());
                }
            }
        }
        return candidates;
    }

    private boolean passesAllGates(RewardSpec spec, RewardContext ctx) {
        return passesWorld(spec, ctx) && passesPermission(spec, ctx) && passesChance(spec, ctx);
    }

    private boolean passesWorld(RewardSpec spec, RewardContext ctx) {
        if (spec.worlds().isEmpty()) {
            return true;
        }
        return ctx.online() && !ctx.worldName().isEmpty() && spec.appliesInWorld(ctx.worldName());
    }

    private boolean passesPermission(RewardSpec spec, RewardContext ctx) {
        return spec.requiredPermission().map(ctx.hasPermission()::test).orElse(true);
    }

    private boolean passesChance(RewardSpec spec, RewardContext ctx) {
        return ctx.rollPasses().test(spec.chancePercent());
    }
}
