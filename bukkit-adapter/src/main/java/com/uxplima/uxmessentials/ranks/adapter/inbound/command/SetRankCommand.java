package com.uxplima.uxmessentials.ranks.adapter.inbound.command;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.ranks.application.SetRank;
import com.uxplima.uxmessentials.ranks.domain.RankLadder;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SetRankCommand implements CommandRegistration {

    public static final String PERMISSION = RanksCommand.PERMISSION;

    private final SetRankExecutor setRank;

    public SetRankCommand(
            SetRank setRank,
            RankLadder ladder,
            PlayerLookup players,
            Scheduler scheduler,
            Logger log,
            Messages messages) {
        this.setRank = new SetRankExecutor(setRank, ladder, players, scheduler, log, messages);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return setRank.under(Commands.literal("setrank").requires(Gate.permission(PERMISSION)))
                .build();
    }

    @Override
    public String description() {
        return "/setrank <player> <rank> to set a player's rank directly.";
    }
}
