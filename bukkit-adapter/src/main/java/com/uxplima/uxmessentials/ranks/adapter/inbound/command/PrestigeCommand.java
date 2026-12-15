package com.uxplima.uxmessentials.ranks.adapter.inbound.command;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.ranks.application.Prestige;
import com.uxplima.uxmessentials.ranks.application.PrestigeResult;
import com.uxplima.uxmessentials.ranks.domain.RanksMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.EconomyPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PrestigeCommand implements CommandRegistration {

    public static final String PERMISSION = EconomyPermissions.RANKS_PRESTIGE;

    private final Prestige prestige;
    private final CommandFeedback feedback;

    public PrestigeCommand(Prestige prestige, Messages messages) {
        this.prestige = Objects.requireNonNull(prestige, "prestige");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("prestige")
                .requires(Gate.permission(PERMISSION))
                .executes(this::run)
                .build();
    }

    @Override
    public String description() {
        return "/prestige to reset to the first rank for a prestige level once you reach the top rank.";
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player player)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        PlayerRef who = BukkitRefs.toRef(player);
        var unused = prestige.prestige(who).thenAccept(result -> {
            if (player.isOnline()) {
                render(player, result);
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private void render(Player player, PrestigeResult result) {
        switch (result.status()) {
            case PRESTIGED ->
                feedback.send(
                        player,
                        RanksMessageKey.RANKS_PRESTIGE_SUCCESS,
                        Map.of(
                                "prestige", String.valueOf(result.newLevel()),
                                "multiplier", format(result.rewardMultiplier())));
            case NOT_AT_TOP -> feedback.send(player, RanksMessageKey.RANKS_PRESTIGE_NOT_MAX_RANK);
            case MAX_LEVEL -> feedback.send(player, RanksMessageKey.RANKS_PRESTIGE_MAX);
            case REQUIREMENTS_NOT_MET -> feedback.send(player, RanksMessageKey.RANKS_PRESTIGE_REQUIREMENTS);
            case CANNOT_AFFORD -> feedback.send(player, RanksMessageKey.RANKS_PRESTIGE_COST);
            case BUSY -> feedback.send(player, RanksMessageKey.RANKS_RANKUP_BUSY);
            case FAILED -> feedback.send(player, RanksMessageKey.RANKS_PRESTIGE_FAILED);
        }
    }

    private static String format(double multiplier) {
        return BigDecimal.valueOf(multiplier).stripTrailingZeros().toPlainString();
    }
}
