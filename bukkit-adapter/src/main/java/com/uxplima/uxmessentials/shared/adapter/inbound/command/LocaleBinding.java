package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.ClientLocales;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.LocaleResolver;
import com.uxplima.uxmessentials.shared.application.message.LocaleScope;
import com.uxplima.uxmessentials.shared.application.port.LocaleStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.InvalidNameException;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LocaleBinding {

    private final LocaleResolver resolver;
    private final CommandFeedback feedback;
    private final Logger log;

    public LocaleBinding(LocaleStore overrides, Locale serverDefault, Messages messages, Logger log) {
        this(new LocaleResolver(overrides, new ClientLocales(), serverDefault), messages, log);
    }

    public LocaleBinding(LocaleResolver resolver, Messages messages, Logger log) {
        this.resolver = Objects.requireNonNull(resolver, "resolver");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
        this.log = Objects.requireNonNull(log, "log");
    }

    public CommandRegistration wrap(CommandRegistration registration) {
        Objects.requireNonNull(registration, "registration");
        return new BoundRegistration(registration, this);
    }

    private LiteralCommandNode<CommandSourceStack> rebind(LiteralCommandNode<CommandSourceStack> node) {
        LiteralArgumentBuilder<CommandSourceStack> builder =
                io.papermc.paper.command.brigadier.Commands.literal(node.getLiteral());
        if (node.getRequirement() != null) {
            builder.requires(node.getRequirement());
        }
        if (node.getCommand() != null) {
            builder.executes(wrapCommand(node.getCommand()));
        }
        for (CommandNode<CommandSourceStack> child : node.getChildren()) {
            builder.then(rebindChild(child));
        }
        return builder.build();
    }

    private com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> rebindChild(
            CommandNode<CommandSourceStack> child) {
        @SuppressWarnings("unchecked")
        com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> builder =
                (com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?>) child.createBuilder();
        if (child.getCommand() != null) {
            builder.executes(wrapCommand(child.getCommand()));
        }
        for (CommandNode<CommandSourceStack> grandchild : child.getChildren()) {
            builder.then(rebindChild(grandchild));
        }
        return builder;
    }

    private Command<CommandSourceStack> wrapCommand(Command<CommandSourceStack> delegate) {
        return ctx -> runBound(ctx, delegate);
    }

    private int runBound(CommandContext<CommandSourceStack> ctx, Command<CommandSourceStack> delegate)
            throws CommandSyntaxException {
        if (Sender.audience(ctx.getSource()) instanceof Player player) {
            return runInLocale(ctx, delegate, player);
        }
        try {
            return delegate.run(ctx);
        } catch (InvalidNameException typed) {
            feedback.send(Sender.audience(ctx.getSource()), SharedMessageKey.COMMAND_NAME_INVALID, limit(typed));
            return Command.SINGLE_SUCCESS;
        } catch (RuntimeException bug) {
            return reportFailure(ctx, Sender.audience(ctx.getSource()), bug);
        }
    }

    private int runInLocale(CommandContext<CommandSourceStack> ctx, Command<CommandSourceStack> delegate, Player player)
            throws CommandSyntaxException {
        Locale resolved = resolveFor(player);
        int[] result = new int[1];
        CommandSyntaxException[] syntax = new CommandSyntaxException[1];
        RuntimeException[] bug = new RuntimeException[1];
        LocaleScope.runWith(player.getUniqueId(), resolved, () -> {
            try {
                result[0] = delegate.run(ctx);
            } catch (CommandSyntaxException control) {
                syntax[0] = control;
            } catch (InvalidNameException typed) {
                feedback.send(player, SharedMessageKey.COMMAND_NAME_INVALID, limit(typed));
                result[0] = Command.SINGLE_SUCCESS;
            } catch (RuntimeException failure) {
                bug[0] = failure;
                feedback.send(player, SharedMessageKey.COMMAND_ERROR);
                result[0] = Command.SINGLE_SUCCESS;
            }
        });
        if (syntax[0] != null) {
            throw syntax[0];
        }
        if (bug[0] != null) {
            logFailure(ctx, bug[0]);
        }
        return result[0];
    }

    private static Map<String, String> limit(InvalidNameException typed) {
        return Map.of("max", Integer.toString(typed.maxLength()));
    }

    private int reportFailure(CommandContext<CommandSourceStack> ctx, CommandSender sender, RuntimeException bug) {
        feedback.send(sender, SharedMessageKey.COMMAND_ERROR);
        logFailure(ctx, bug);
        return Command.SINGLE_SUCCESS;
    }

    private void logFailure(CommandContext<CommandSourceStack> ctx, RuntimeException bug) {
        log.error("event=command_failed input=" + ctx.getInput(), bug);
    }

    private Locale resolveFor(Player player) {
        return resolver.resolveAt(BukkitRefs.toRef(player), player.locale());
    }

    private record BoundRegistration(CommandRegistration delegate, LocaleBinding binding)
            implements CommandRegistration {

        @Override
        public LiteralCommandNode<CommandSourceStack> build() {
            return binding.rebind(delegate.build());
        }

        @Override
        public String description() {
            return delegate.description();
        }

        @Override
        public List<String> aliases() {
            return delegate.aliases();
        }

        @Override
        public String commandId() {
            return delegate.commandId();
        }

        @Override
        public String defaultName() {
            return delegate.defaultName();
        }

        @Override
        public List<String> defaultAliases() {
            return delegate.defaultAliases();
        }

        @Override
        public boolean declared() {

            return delegate.declared();
        }

        @Override
        public Optional<Command<CommandSourceStack>> guiRoot() {
            return delegate.guiRoot();
        }
    }
}
