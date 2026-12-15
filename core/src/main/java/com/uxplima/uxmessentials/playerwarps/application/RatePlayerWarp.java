package com.uxplima.uxmessentials.playerwarps.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpRatingStore;
import com.uxplima.uxmessentials.playerwarps.domain.BayesianRating;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.RatingSummary;
import com.uxplima.uxmessentials.playerwarps.domain.RewardSpec;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class RatePlayerWarp {

    private static final String RATER_REWARD_ID = "rate";
    private static final String OWNER_REWARD_PREFIX = "rater:";
    private static final String RATER_KIND = "RATER";
    private static final String OWNER_KIND = "OWNER";

    private final PlayerWarpRepository repository;
    private final WarpRatingStore ratings;
    private final Notifier notifier;
    private final BayesianRating scoring;
    private final Clock clock;
    private final Optional<RatingRewards> rewards;

    public RatePlayerWarp(
            PlayerWarpRepository repository,
            WarpRatingStore ratings,
            Notifier notifier,
            BayesianRating scoring,
            Clock clock,
            Optional<RatingRewards> rewards) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ratings = Objects.requireNonNull(ratings, "ratings");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scoring = Objects.requireNonNull(scoring, "scoring");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
    }

    public Result<Unit, PlayerWarpError> rate(PlayerRef actor, PlayerWarpName name, int stars) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        if (stars < 1 || stars > 5) {
            notifier.send(actor, PlayerWarpError.RATING_INVALID.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.RATING_INVALID);
        }
        Optional<PlayerWarp> found = repository.findByName(name);
        if (found.isEmpty()) {
            notifier.send(actor, PlayerWarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.NOT_FOUND);
        }
        PlayerWarp warp = found.get();
        if (warp.owner().uuid().equals(actor.uuid())) {
            notifier.send(actor, PlayerWarpError.CANNOT_RATE_OWN.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.CANNOT_RATE_OWN);
        }
        PlayerWarpId id = warp.id().orElseThrow();
        ratings.put(id, actor.uuid(), stars, clock.instant());
        RatingSummary rollup = scoring.summarise(ratings.tally(id), ratings.globalMean());
        repository.updateRating(id, rollup);
        notifier.send(
                actor,
                PlayerwarpsMessageKey.PWARP_RATED,
                Map.of("warp", name.value(), "rating", Integer.toString(stars)));
        rewards.ifPresent(active -> grantRewards(active, actor, warp, id));
        return Result.ok();
    }

    private void grantRewards(RatingRewards active, PlayerRef actor, PlayerWarp warp, PlayerWarpId id) {
        Instant now = clock.instant();
        rewardRater(active, actor, warp.name(), id, now);
        rewardOwner(active, actor, warp, id, now);
    }

    private void rewardRater(RatingRewards active, PlayerRef actor, PlayerWarpName name, PlayerWarpId id, Instant now) {
        RewardSpec reward = active.config().raterReward();
        if (reward.isEmpty() || active.store().hasAwarded(actor.uuid(), id, RATER_REWARD_ID)) {
            return;
        }
        active.granter().grant(actor, reward);
        active.store().record(actor.uuid(), id, RATER_REWARD_ID, RATER_KIND, now);
        notifier.send(actor, PlayerwarpsMessageKey.PWARP_RATE_REWARDED, Map.of("warp", name.value()));
    }

    private void rewardOwner(RatingRewards active, PlayerRef actor, PlayerWarp warp, PlayerWarpId id, Instant now) {
        RewardSpec reward = active.config().ownerReward();
        if (reward.isEmpty()) {
            return;
        }
        PlayerRef owner = warp.owner();
        String rewardId = OWNER_REWARD_PREFIX + actor.uuid();
        if (active.store().hasAwarded(owner.uuid(), id, rewardId)) {
            return;
        }
        active.granter().grant(owner, reward);
        active.store().record(owner.uuid(), id, rewardId, OWNER_KIND, now);
        notifier.send(
                owner,
                PlayerwarpsMessageKey.PWARP_RATE_REWARD_OWNER,
                Map.of("warp", warp.name().value(), "player", actor.name()));
    }
}
