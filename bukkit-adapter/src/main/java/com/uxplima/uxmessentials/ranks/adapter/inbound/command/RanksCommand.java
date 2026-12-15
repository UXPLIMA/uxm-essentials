package com.uxplima.uxmessentials.ranks.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.ranks.adapter.inbound.gui.RanksPanelMenu;
import com.uxplima.uxmessentials.ranks.application.CurrentRank;
import com.uxplima.uxmessentials.ranks.application.SetRank;
import com.uxplima.uxmessentials.ranks.domain.RankLadder;
import com.uxplima.uxmessentials.ranks.domain.RankStanding;
import com.uxplima.uxmessentials.ranks.domain.RanksMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.application.permission.EconomyPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RanksCommand implements CommandRegistration {

    public static final String PERMISSION = EconomyPermissions.RANKS_ADMIN;

    public static final String GUI_PERMISSION = EconomyPermissions.RANKS_GUI;

    private final SetRankExecutor setRank;
    private final Optional<RanksPanelMenu> panel;
    private final CurrentRank currentRank;
    private final Scheduler scheduler;
    private final Logger log;
    private final Messages messages;
    private final CommandFeedback feedback;

    public RanksCommand(
            SetRank setRank,
            RankLadder ladder,
            Optional<RanksPanelMenu> panel,
            CurrentRank currentRank,
            PlayerLookup players,
            Scheduler scheduler,
            Logger log,
            Messages messages) {
        this.setRank = new SetRankExecutor(
                Objects.requireNonNull(setRank, "setRank"),
                Objects.requireNonNull(ladder, "ladder"),
                Objects.requireNonNull(players, "players"),
                Objects.requireNonNull(scheduler, "scheduler"),
                Objects.requireNonNull(log, "log"),
                messages);
        this.panel = Objects.requireNonNull(panel, "panel");
        this.currentRank = Objects.requireNonNull(currentRank, "currentRank");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.feedback = new CommandFeedback(messages);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("ranks")
                .requires(Gate.permission(PERMISSION).or(Gate.permission(GUI_PERMISSION)))
                .then(setRank.under(Commands.literal("setrank").requires(Gate.permission(PERMISSION))));
        root.executes(this::answer);
        return root.build();
    }

    @Override
    public String description() {
        return panel.isPresent()
                ? "/ranks to open the ladder panel; /ranks setrank <player> <rank> to set a player's rank directly."
                : "/ranks setrank <player> <rank> to set a player's rank directly.";
    }

    private int answer(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player player)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        if (panel.isPresent()) {
            panel.orElseThrow().open(player, BukkitRefs.toRef(player));
            return Command.SINGLE_SUCCESS;
        }
        tellStanding(player);
        return Command.SINGLE_SUCCESS;
    }

    private void tellStanding(Player player) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        Optional<RankStanding> standing = currentRank.of(player.getUniqueId());
        if (standing.isPresent()) {
            sendStanding(player, viewer, standing);
            return;
        }
        scheduler.async(() -> {
            try {
                Optional<RankStanding> loaded = currentRank.load(viewer.uuid());
                scheduler.onEntity(viewer, () -> sendStanding(player, viewer, loaded));
            } catch (RuntimeException failure) {
                log.error("failed to read the rank of player " + viewer.uuid(), failure);
                scheduler.onEntity(viewer, () -> feedback.send(player, SharedMessageKey.COMMAND_ERROR));
            }
        });
    }

    private void sendStanding(Player player, PlayerRef viewer, Optional<RankStanding> standing) {
        String rank = standing.map(held -> TrustedMarkup.of(held.rank().displayName()))
                .orElseGet(() -> messages.fragment(viewer, RanksMessageKey.RANKS_GUI_MAX, Map.of()));
        String prestige =
                Integer.toString(standing.map(held -> held.prestige().level()).orElse(0));
        feedback.send(
                player,
                RanksMessageKey.RANKS_CURRENT,
                Map.of(
                        "rank", rank,
                        "prestige", prestige));
    }
}
