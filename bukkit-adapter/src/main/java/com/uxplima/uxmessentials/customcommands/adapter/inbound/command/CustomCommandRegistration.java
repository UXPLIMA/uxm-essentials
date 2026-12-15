package com.uxplima.uxmessentials.customcommands.adapter.inbound.command;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.customcommands.application.RunCustomCommand;
import com.uxplima.uxmessentials.customcommands.application.RunOutcome;
import com.uxplima.uxmessentials.customcommands.domain.CustomCommand;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ArgumentNodes;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ArgumentSpec;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;

public final class CustomCommandRegistration implements CommandRegistration {

    private static final String KEY_PREFIX = "custom:";

    private static final String RAW_ARGUMENTS = "args";

    private final CustomCommand command;
    private final List<ArgumentSpec> arguments;
    private final RunCustomCommand runner;
    private final Supplier<CustomCommand> live;
    private final CommandFeedback feedback;

    public CustomCommandRegistration(
            CustomCommand command,
            List<ArgumentSpec> arguments,
            RunCustomCommand runner,
            Supplier<CustomCommand> live,
            CommandFeedback feedback) {
        this.command = Objects.requireNonNull(command, "command");
        this.arguments = List.copyOf(Objects.requireNonNull(arguments, "arguments"));
        this.runner = Objects.requireNonNull(runner, "runner");
        this.live = Objects.requireNonNull(live, "live");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
    }

    public CustomCommandRegistration(
            CustomCommand command, List<ArgumentSpec> arguments, RunCustomCommand runner, CommandFeedback feedback) {
        this(command, arguments, runner, () -> command, feedback);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> literal =
                Commands.literal(command.literal().name());
        command.permission().ifPresent(node -> literal.requires(Gate.permission(node)));
        if (arguments.isEmpty()) {
            return literal.executes(this::run).build();
        }
        return literal.then(ArgumentNodes.chain(arguments, this::run)).build();
    }

    @Override
    public List<String> aliases() {
        return command.literal().aliases();
    }

    @Override
    public boolean declared() {
        return false;
    }

    @Override
    public String description() {
        return command.usage().orElseGet(command::description);
    }

    @Override
    public String commandId() {
        return KEY_PREFIX + command.id().value();
    }

    @Override
    public String defaultName() {
        return command.literal().name();
    }

    @Override
    public List<String> defaultAliases() {
        return command.literal().aliases();
    }

    public Map<String, List<String>> localizedAliases() {
        return command.literal().localizedAliases();
    }

    public CustomCommand definition() {
        return command;
    }

    private int run(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSender sender = Sender.audience(ctx.getSource());
        ArgumentNodes.Reading reading = ArgumentNodes.read(ctx, arguments);
        if (reading instanceof ArgumentNodes.Reading.Unmatched unmatched) {
            feedback.send(
                    sender, PlayerArgument.miss(ctx, unmatched.argument(), SharedMessageKey.COMMAND_UNKNOWN_PLAYER));
            return 0;
        }
        Map<String, String> values = new LinkedHashMap<>(((ArgumentNodes.Reading.Values) reading).values());
        values.put(RAW_ARGUMENTS, remainder(ctx.getInput()));
        RunOutcome outcome = runner.run(live.get(), CommandFeedback.refOf(sender), !(sender instanceof Player), values);
        return switch (outcome) {
            case RunOutcome.Ok ignored -> Command.SINGLE_SUCCESS;
            case RunOutcome.WarmupStarted ignored -> Command.SINGLE_SUCCESS;
            default -> 0;
        };
    }

    private static String remainder(String input) {
        int space = input.indexOf(' ');
        return space < 0 ? "" : input.substring(space + 1).strip();
    }
}
