package com.uxplima.uxmessentials.ranks.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.ranks.application.RanksConfig.PrestigeSettings;
import com.uxplima.uxmessentials.ranks.application.port.OwedCredits;
import com.uxplima.uxmessentials.ranks.application.port.PlayerRankRepository;
import com.uxplima.uxmessentials.ranks.application.port.RankEconomy;
import com.uxplima.uxmessentials.ranks.application.port.RankRequirementEvaluator;
import com.uxplima.uxmessentials.ranks.domain.Rank;
import com.uxplima.uxmessentials.ranks.domain.RankLadder;
import com.uxplima.uxmessentials.ranks.domain.RankRequirement;
import com.uxplima.uxmessentials.ranks.domain.RankStanding;
import com.uxplima.uxmessentials.ranks.domain.event.PlayerPrestiged;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class Prestige {

    private static final String DEFAULT_CURRENCY = "default";

    private final CurrentRank currentRank;
    private final PlayerRankRepository repository;
    private final RankLadder ladder;
    private final RankRequirementEvaluator requirements;
    private final RankActions actions;
    private final Optional<RankEconomy> economy;
    private final PrestigeSettings settings;
    private final DomainEventPublisher events;
    private final Scheduler scheduler;
    private final Logger log;
    private final ChargeRefunds refunds;
    private final Set<UUID> inFlight = ConcurrentHashMap.newKeySet();

    public Prestige(
            CurrentRank currentRank,
            PlayerRankRepository repository,
            RankLadder ladder,
            RankRequirementEvaluator requirements,
            RankActions actions,
            Optional<RankEconomy> economy,
            Optional<OwedCredits> owed,
            PrestigeSettings settings,
            DomainEventPublisher events,
            Scheduler scheduler,
            Logger log) {
        this.currentRank = Objects.requireNonNull(currentRank, "currentRank");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ladder = Objects.requireNonNull(ladder, "ladder");
        this.requirements = Objects.requireNonNull(requirements, "requirements");
        this.actions = Objects.requireNonNull(actions, "actions");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.events = Objects.requireNonNull(events, "events");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.refunds = new ChargeRefunds(economy, owed, log);
    }

    public CompletableFuture<PrestigeResult> prestige(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        UUID id = who.uuid();
        if (!inFlight.add(id)) {
            return CompletableFuture.completedFuture(PrestigeResult.busy());
        }
        CompletableFuture<PrestigeResult> answer = new CompletableFuture<>();
        CompletableFuture<PrestigeResult> released = answer.whenComplete((result, failure) -> inFlight.remove(id));
        try {
            check(who, answer);
        } catch (RuntimeException failure) {
            log.error("prestige check failed for player " + id, failure);
            answer.complete(PrestigeResult.failed());
        } catch (Error error) {
            answer.complete(PrestigeResult.failed());
            throw error;
        }
        return released;
    }

    private void check(PlayerRef who, CompletableFuture<PrestigeResult> answer) {
        Optional<RankStanding> standing = currentRank.of(who.uuid());
        if (standing.isEmpty()) {
            answer.complete(ladder.isEmpty() ? PrestigeResult.notAtTop() : PrestigeResult.busy());
            return;
        }
        if (ladder.next(standing.get().rank().id()).isPresent()) {
            answer.complete(PrestigeResult.notAtTop());
            return;
        }
        if (!standing.get().prestige().belowCap(settings.maxLevel())) {
            answer.complete(PrestigeResult.maxLevel());
            return;
        }
        List<RankRequirement> needs = parseRequirements();
        if (!requirements.passesLive(who, needs)) {
            answer.complete(PrestigeResult.requirementsNotMet());
            return;
        }
        Rank first = ladder.first().orElseThrow();
        Reset reset = new Reset(who, first, standing.get().prestige().increment(), needs, price());
        scheduler.async(() -> commit(reset, answer));
    }

    private void commit(Reset reset, CompletableFuture<PrestigeResult> answer) {
        PrestigeResult result = PrestigeResult.failed();
        boolean handedOff = false;
        try {
            result = chargeAndSave(reset);
            PrestigeResult settled = result;
            scheduler.onEntity(
                    reset.who(),
                    () -> finish(reset, settled, true, answer),
                    () -> finish(reset, settled, false, answer));
            handedOff = true;
        } finally {
            if (!handedOff) {
                answer.complete(result);
            }
        }
    }

    private PrestigeResult chargeAndSave(Reset reset) {
        PlayerRef who = reset.who();
        boolean charged = false;
        try {
            if (!requirements.passesStored(who, reset.needs())) {
                return PrestigeResult.requirementsNotMet();
            }
            if (reset.isPriced()) {
                if (!economy.orElseThrow().withdraw(who, reset.cost(), DEFAULT_CURRENCY)) {
                    return PrestigeResult.cannotAfford();
                }
                charged = true;
            }
            repository.save(who.uuid(), reset.first().id(), reset.level());
            return PrestigeResult.prestiged(reset.level(), reset.level().rewardMultiplier(settings.rewardMultiplier()));
        } catch (RuntimeException failure) {
            log.error("prestige could not be stored for player " + who.uuid(), failure);
            if (charged) {
                refund(reset);
            }
            return PrestigeResult.failed();
        } catch (Error error) {
            if (charged) {
                refund(reset);
            }
            throw error;
        }
    }

    private void refund(Reset reset) {
        refunds.giveBack(reset.who(), reset.cost(), DEFAULT_CURRENCY, "prestige");
    }

    private void finish(Reset reset, PrestigeResult result, boolean present, CompletableFuture<PrestigeResult> answer) {
        try {
            if (result.status() == PrestigeResult.Status.PRESTIGED) {
                actions.deliver(reset.who(), settings.actions(), present);
                events.publish(new PlayerPrestiged(reset.who(), reset.level().level(), result.rewardMultiplier()));
            }
        } catch (RuntimeException failure) {
            log.error("prestige event failed for player " + reset.who().uuid(), failure);
        } finally {
            answer.complete(result);
        }
    }

    private BigDecimal price() {
        if (settings.cost() <= 0L || economy.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(settings.cost());
    }

    private List<RankRequirement> parseRequirements() {
        return settings.requirements().stream()
                .map(RankRequirement::parse)
                .flatMap(Optional::stream)
                .toList();
    }

    private record Reset(
            PlayerRef who,
            Rank first,
            com.uxplima.uxmessentials.ranks.domain.Prestige level,
            List<RankRequirement> needs,
            BigDecimal cost) {

        boolean isPriced() {
            return cost.signum() > 0;
        }
    }
}
