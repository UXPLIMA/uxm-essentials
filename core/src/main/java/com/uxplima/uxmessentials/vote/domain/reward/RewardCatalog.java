package com.uxplima.uxmessentials.vote.domain.reward;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public record RewardCatalog(
        List<RewardSpec> perVote,
        Map<String, List<RewardSpec>> perSite,
        List<RewardSpec> firstVote,
        List<MilestoneReward> milestones,
        List<StreakReward> streaks) {

    public RewardCatalog {
        Objects.requireNonNull(perVote, "perVote");
        Objects.requireNonNull(perSite, "perSite");
        Objects.requireNonNull(firstVote, "firstVote");
        Objects.requireNonNull(milestones, "milestones");
        Objects.requireNonNull(streaks, "streaks");
        perVote = List.copyOf(perVote);
        perSite = lowerCasedCopy(perSite);
        firstVote = List.copyOf(firstVote);
        milestones = List.copyOf(milestones);
        streaks = List.copyOf(streaks);
    }

    public static RewardCatalog empty() {
        return new RewardCatalog(List.of(), Map.of(), List.of(), List.of(), List.of());
    }

    public List<RewardSpec> forSite(String service) {
        Objects.requireNonNull(service, "service");
        return perSite.getOrDefault(service.toLowerCase(Locale.ROOT), List.of());
    }

    private static Map<String, List<RewardSpec>> lowerCasedCopy(Map<String, List<RewardSpec>> source) {
        Map<String, List<RewardSpec>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, List<RewardSpec>> entry : source.entrySet()) {
            String key = Objects.requireNonNull(entry.getKey(), "perSite key").toLowerCase(Locale.ROOT);
            copy.put(key, List.copyOf(entry.getValue()));
        }
        return Map.copyOf(copy);
    }
}
