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

/**
 * Binds the requesting player's resolved locale into {@link LocaleScope} at the inbound command boundary.
 *
 * <p>A command runs on the player's region thread, where {@code Player.locale()} is a legal call. This
 * decorator captures that client locale once at dispatch, folds in any persisted {@code /lang} override,
 * and binds the result for the requesting player for the duration of the handler, so every synchronous
 * {@code messages.resolve(...)} the handler makes for that player renders in their language without threading a
 * {@code Locale} through any signature. A line for any other player resolves in that player's own language. The
 * binding does not cross an executor hop; after one, the resolver reads the reader's client locale.
 *
 * <p>It wraps a built Brigadier tree by rebuilding each node with the same requirement and a
 * scope-binding {@link Command}, so the binding applies uniformly to every executor in the command
 * the root and every argument leaf: rather than each handler opening its own scope.
 *
 * <p>Being the one wrapper every published command passes through, this is also the last line of defence
 * against a handler bug. An unexpected {@link RuntimeException} from an executor would otherwise reach
 * Paper's dispatcher and leave the player with a raw red "unexpected error" plus a console stacktrace; here
 * it is caught, recorded for the operator with the offending input, and answered with the localized
 * {@link SharedMessageKey#COMMAND_ERROR} line, reporting the command handled so Brigadier adds no usage spam.
 * An {@link InvalidNameException} is input, not a bug: it is answered with
 * {@link SharedMessageKey#COMMAND_NAME_INVALID} naming the limit, and nothing is logged.
 * A {@link CommandSyntaxException} is Brigadier's own control flow (usage / parse failures) and is always
 * rethrown unchanged.
 */
@NullMarked
public final class LocaleBinding {

    private final LocaleResolver resolver;
    private final CommandFeedback feedback;
    private final Logger log;

    /** A binding that follows the client and forces nothing, with {@code serverDefault} as the default. */
    public LocaleBinding(LocaleStore overrides, Locale serverDefault, Messages messages, Logger log) {
        this(new LocaleResolver(overrides, new ClientLocales(), serverDefault), messages, log);
    }

    /** A binding that resolves with the server's own rules, the ones every other line is written by. */
    public LocaleBinding(LocaleResolver resolver, Messages messages, Logger log) {
        this.resolver = Objects.requireNonNull(resolver, "resolver");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
        this.log = Objects.requireNonNull(log, "log");
    }

    /** Wrap {@code registration} so every executor in its tree runs with the locale bound. */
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
        @SuppressWarnings("unchecked") // createBuilder() reproduces the node's own builder type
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
            return delegate.run(ctx); // console / command block has no client locale to bind
        } catch (InvalidNameException typed) {
            feedback.send(Sender.audience(ctx.getSource()), SharedMessageKey.COMMAND_NAME_INVALID, limit(typed));
            return Command.SINGLE_SUCCESS;
        } catch (RuntimeException bug) {
            // CommandSyntaxException is checked, so it slips past this catch and surfaces as Brigadier expects.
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
                syntax[0] = control; // Brigadier control flow: rethrown untouched below.
            } catch (InvalidNameException typed) {
                // Input, not a bug: the player hears the limit and the console stays quiet.
                feedback.send(player, SharedMessageKey.COMMAND_NAME_INVALID, limit(typed));
                result[0] = Command.SINGLE_SUCCESS;
            } catch (RuntimeException failure) {
                bug[0] = failure;
                feedback.send(player, SharedMessageKey.COMMAND_ERROR); // in scope: renders in the bound locale
                result[0] = Command.SINGLE_SUCCESS;
            }
        });
        if (syntax[0] != null) {
            throw syntax[0];
        }
        if (bug[0] != null) {
            logFailure(ctx, bug[0]); // the player already saw the friendly reply inside the scope
        }
        return result[0];
    }

    private static Map<String, String> limit(InvalidNameException typed) {
        return Map.of("max", Integer.toString(typed.maxLength()));
    }

    /** Answer a non-player source with the friendly line, record the fault, and report the command handled. */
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

    /** A {@link CommandRegistration} whose built tree is rebound to carry the locale scope. */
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
