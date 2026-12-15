package com.uxplima.uxmessentials.ranks.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.ranks.application.port.OwedCredits;
import com.uxplima.uxmessentials.ranks.application.port.PlayerRankRepository;
import com.uxplima.uxmessentials.ranks.application.port.RankEconomy;
import com.uxplima.uxmessentials.ranks.application.port.RankRequirementEvaluator;
import com.uxplima.uxmessentials.ranks.domain.Rank;
import com.uxplima.uxmessentials.ranks.domain.RankLadder;
import com.uxplima.uxmessentials.ranks.domain.RankRequirement;
import com.uxplima.uxmessentials.ranks.domain.RankStanding;
import com.uxplima.uxmessentials.ranks.domain.event.PlayerRankedUp;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class Rankup {

    private static final String DEFAULT_CURRENCY = "default";

    private final CurrentRank currentRank;
    private final PlayerRankRepository repository;
    private final RankLadder ladder;
    private final RankRequirementEvaluator requirements;
    private final RankActions actions;
    private final Optional<RankEconomy> economy;
    private final DomainEventPublisher events;
    private final Scheduler scheduler;
    private final Logger log;
    private final ChargeRefunds refunds;
    private final Set<UUID> inFlight = ConcurrentHashMap.newKeySet();

    public Rankup(
            CurrentRank currentRank,
            PlayerRankRepository repository,
            RankLadder ladder,
            RankRequirementEvaluator requirements,
            RankActions actions,
            Optional<RankEconomy> economy,
            Optional<OwedCredits> owed,
            DomainEventPublisher events,
            Scheduler scheduler,
            Logger log) {
        this.currentRank = Objects.requireNonNull(currentRank, "currentRank");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ladder = Objects.requireNonNull(ladder, "ladder");
        this.requirements = Objects.requireNonNull(requirements, "requirements");
        this.actions = Objects.requireNonNull(actions, "actions");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.events = Objects.requireNonNull(events, "events");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.refunds = new ChargeRefunds(economy, owed, log);
    }

    public CompletableFuture<RankupResult> rankUp(PlayerRef who) {
        return rankUp(who, true);
    }

    public CompletableFuture<RankupResult> rankUp(PlayerRef who, boolean charge) {
        Objects.requireNonNull(who, "who");
        UUID id = who.uuid();
        if (!inFlight.add(id)) {
            return CompletableFuture.completedFuture(RankupResult.busy());
        }
        CompletableFuture<RankupResult> answer = new CompletableFuture<>();
        CompletableFuture<RankupResult> released = answer.whenComplete((result, failure) -> inFlight.remove(id));
        try {
            check(who, charge, answer);
        } catch (RuntimeException failure) {
            log.error("rankup check failed for player " + id, failure);
            answer.complete(RankupResult.failed());
        } catch (Error error) {
            answer.complete(RankupResult.failed());
            throw error;
        }
        return released;
    }

    private void check(PlayerRef who, boolean charge, CompletableFuture<RankupResult> answer) {
        Optional<RankStanding> standing = currentRank.of(who.uuid());
        if (standing.isEmpty()) {
            answer.complete(ladder.isEmpty() ? RankupResult.alreadyMax() : RankupResult.busy());
            return;
        }
        Optional<Rank> next = ladder.next(standing.get().rank().id());
        if (next.isEmpty()) {
            answer.complete(RankupResult.alreadyMax());
            return;
        }
        Rank target = next.get();
        List<RankRequirement> needs = parseRequirements(target);
        if (!requirements.passesLive(who, needs)) {
            answer.complete(RankupResult.requirementsNotMet());
            return;
        }
        Advance advance = new Advance(who, standing.get(), target, needs, charge ? price(target) : BigDecimal.ZERO);
        scheduler.async(() -> commit(advance, answer));
    }

    private void commit(Advance advance, CompletableFuture<RankupResult> answer) {
        RankupResult result = RankupResult.failed();
        boolean handedOff = false;
        try {
            result = chargeAndSave(advance);
            RankupResult settled = result;
            scheduler.onEntity(
                    advance.who(),
                    () -> finish(advance, settled, true, answer),
                    () -> finish(advance, settled, false, answer));
            handedOff = true;
        } finally {
            if (!handedOff) {
                answer.complete(result);
            }
        }
    }

    private RankupResult chargeAndSave(Advance advance) {
        PlayerRef who = advance.who();
        boolean charged = false;
        try {
            if (!requirements.passesStored(who, advance.needs())) {
                return RankupResult.requirementsNotMet();
            }
            if (advance.isPriced()) {
                if (!economy.orElseThrow().withdraw(who, advance.cost(), DEFAULT_CURRENCY)) {
                    return RankupResult.cannotAfford();
                }
                charged = true;
            }
            repository.save(who.uuid(), advance.target().id(), advance.from().prestige());
            return RankupResult.rankedUp(advance.target());
        } catch (RuntimeException failure) {
            log.error("rankup could not be stored for player " + who.uuid(), failure);
            if (charged) {
                refund(advance);
            }
            return RankupResult.failed();
        } catch (Error error) {
            if (charged) {
                refund(advance);
            }
            throw error;
        }
    }

    private void refund(Advance advance) {
        refunds.giveBack(advance.who(), advance.cost(), DEFAULT_CURRENCY, "rankup");
    }

    private void finish(Advance advance, RankupResult result, boolean present, CompletableFuture<RankupResult> answer) {
        try {
            if (result.status() == RankupResult.Status.RANKED_UP) {
                actions.deliver(advance.who(), advance.target().actions(), present);
                events.publish(new PlayerRankedUp(
                        advance.who(),
                        advance.from().rank().id(),
                        advance.target().id()));
            }
        } catch (RuntimeException failure) {
            log.error("rankup event failed for player " + advance.who().uuid(), failure);
        } finally {
            answer.complete(result);
        }
    }

    private BigDecimal price(Rank target) {
        if (target.cost() <= 0L || economy.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(target.cost());
    }

    private static List<RankRequirement> parseRequirements(Rank target) {
        return target.requirements().stream()
                .map(RankRequirement::parse)
                .flatMap(Optional::stream)
                .toList();
    }

    private record Advance(
            PlayerRef who, RankStanding from, Rank target, List<RankRequirement> needs, BigDecimal cost) {

        boolean isPriced() {
            return cost.signum() > 0;
        }
    }
}
