package com.uxplima.uxmessentials.vote.adapter.outbound;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickCommandRunner;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.vote.application.port.RewardDispatcher;
import com.uxplima.uxmlib.condition.action.NameFill;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitRewardDispatcher implements RewardDispatcher {

    private final Scheduler scheduler;
    private final ClickCommandRunner commands;
    private final Logger log;

    public BukkitRewardDispatcher(Scheduler scheduler, ClickCommandRunner commands, Logger log) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.commands = Objects.requireNonNull(commands, "commands");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public void dispatch(List<String> commands, String playerName) {
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(playerName, "playerName");
        if (commands.isEmpty()) {
            return;
        }
        scheduler.onGlobal(() -> runAll(commands, playerName));
    }

    private void runAll(List<String> lines, String playerName) {
        for (String line : lines) {
            NameFill.into(line, playerName)
                    .ifPresentOrElse(
                            commands::runAsConsole,
                            () -> log.warn(
                                    "event=vote_reward_command_skipped player={} reason=not_an_account_name",
                                    playerName));
        }
    }
}
