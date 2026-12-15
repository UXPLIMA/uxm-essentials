package com.uxplima.uxmessentials.shared.adapter.outbound.action;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FilteredClickCommandRunner implements ClickCommandRunner {

    private final ClickCommandRunner delegate;
    private final BlockedCommands blocked;
    private final Logger log;

    public FilteredClickCommandRunner(ClickCommandRunner delegate, BlockedCommands blocked, Logger log) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.blocked = Objects.requireNonNull(blocked, "blocked");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public void runAsConsole(String command) {
        if (allowed(command)) {
            delegate.runAsConsole(command);
        }
    }

    @Override
    public void runAsPlayer(Player player, String command) {
        if (allowed(command)) {
            delegate.runAsPlayer(player, command);
        }
    }

    @Override
    public void runAsPlayerOp(Player player, String command) {
        if (allowed(command)) {
            delegate.runAsPlayerOp(player, command);
        }
    }

    private boolean allowed(String command) {
        Objects.requireNonNull(command, "command");
        if (blocked.isBlocked(command)) {
            log.warn("event=click_command_blocked command={}", command);
            return false;
        }
        return true;
    }
}
