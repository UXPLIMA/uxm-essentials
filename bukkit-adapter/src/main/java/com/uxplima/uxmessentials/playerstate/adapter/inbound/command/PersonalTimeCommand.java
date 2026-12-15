package com.uxplima.uxmessentials.playerstate.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.playerstate.adapter.PlayerStateServices;
import com.uxplima.uxmessentials.playerstate.domain.PersonalTime;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PersonalTimeCommand extends PlayerstateCommandSupport implements CommandRegistration {

    private static final String PERMISSION = PlayerstatePermissions.PTIME_USE;

    private static final List<String> VALUES =
            List.of("day", "noon", "sunset", "night", "midnight", "sunrise", "reset");

    public PersonalTimeCommand(PlayerStateServices services, Messages messages) {
        super(services, messages);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("ptime")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.argument("value", Args.token())
                        .suggests(CommandSuggestions.fromStrings(() -> VALUES))
                        .executes(this::set))
                .build();
    }

    @Override
    public String description() {
        return "Set your personal time.";
    }

    private int set(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        Optional<PersonalTime> time = PersonalTime.parse(ctx.getArgument("value", String.class));
        if (time.isEmpty()) {
            feedback.send(sender, PlayerstateMessageKey.PTIME_INVALID, Map.of());
            return 0;
        }
        services.personalTime().apply(ref(sender), time.get());
        return Command.SINGLE_SUCCESS;
    }
}
