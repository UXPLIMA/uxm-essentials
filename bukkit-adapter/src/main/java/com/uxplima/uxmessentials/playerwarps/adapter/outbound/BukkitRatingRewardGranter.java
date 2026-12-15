package com.uxplima.uxmessentials.playerwarps.adapter.outbound;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpEconomy;
import com.uxplima.uxmessentials.playerwarps.application.port.RatingRewardGranter;
import com.uxplima.uxmessentials.playerwarps.domain.ChargeError;
import com.uxplima.uxmessentials.playerwarps.domain.RewardSpec;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickCommandRunner;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmlib.condition.action.NameFill;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitRatingRewardGranter implements RatingRewardGranter {

    private final Optional<PlayerWarpEconomy> economy;
    private final Scheduler scheduler;
    private final ClickCommandRunner commands;
    private final Logger log;

    public BukkitRatingRewardGranter(
            Optional<PlayerWarpEconomy> economy, Scheduler scheduler, ClickCommandRunner commands, Logger log) {
        this.economy = Objects.requireNonNull(economy, "economy");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.commands = Objects.requireNonNull(commands, "commands");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public void grant(PlayerRef subject, RewardSpec spec) {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(spec, "spec");
        spec.money().ifPresent(amount -> creditMoney(subject, amount, spec.currencyId()));
        spec.command().ifPresent(template -> dispatchCommand(subject, template));
    }

    private void creditMoney(PlayerRef subject, BigDecimal amount, String currencyId) {
        if (economy.isEmpty()) {
            log.warn("event=pwarp_rate_reward_no_economy player={} detail=money_reward_skipped", subject.uuid());
            return;
        }
        Result<Unit, ChargeError> result = economy.orElseThrow().refund(subject, amount, currencyId);
        if (result.isErr()) {
            log.warn("event=pwarp_rate_reward_credit_failed player={} error={}", subject.uuid(), result.errorOrThrow());
        }
    }

    private void dispatchCommand(PlayerRef subject, String template) {
        NameFill.into(template, subject.name())
                .ifPresentOrElse(
                        resolved -> scheduler.onGlobal(() -> commands.runAsConsole(resolved)),
                        () -> log.warn(
                                "event=pwarp_rate_reward_command_skipped player={} reason=not_an_account_name",
                                subject.uuid()));
    }
}
