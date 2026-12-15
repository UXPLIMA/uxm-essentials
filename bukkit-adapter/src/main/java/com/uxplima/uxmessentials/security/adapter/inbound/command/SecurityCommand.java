package com.uxplima.uxmessentials.security.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.command.CommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.security.adapter.NetworkVerification;
import com.uxplima.uxmessentials.security.application.FactorScope;
import com.uxplima.uxmessentials.security.application.ForceReverification;
import com.uxplima.uxmessentials.security.application.ForceReverification.ForceResult;
import com.uxplima.uxmessentials.security.application.ResetFactors;
import com.uxplima.uxmessentials.security.application.ResetFactors.ResetResult;
import com.uxplima.uxmessentials.security.application.SessionCarry;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SecurityCommand extends SecurityCommandSupport implements CommandRegistration {

    public static final String PERMISSION = EnforcementPermissions.SECURITY_ADMIN;

    public static final String FORCE_PERMISSION = EnforcementPermissions.SECURITY_FORCE;

    public static final String RESET_PERMISSION = EnforcementPermissions.SECURITY_RESET;

    private static final List<String> SCOPES = List.of("totp", "pin", "all");

    private final TwoFactorRepository repository;
    private final ForceReverification forceReverification;
    private final ResetFactors resetFactors;
    private final NetworkVerification verification;
    private final SessionCarry carry;
    private final PlayerLookup lookup;
    private final Logger log;

    public SecurityCommand(
            TwoFactorRepository repository,
            ForceReverification forceReverification,
            ResetFactors resetFactors,
            NetworkVerification verification,
            SessionCarry carry,
            PlayerLookup lookup,
            Logger log,
            Scheduler scheduler,
            Messages messages,
            MessageSink sink) {
        super(scheduler, messages, sink);
        this.repository = Objects.requireNonNull(repository, "repository");
        this.forceReverification = Objects.requireNonNull(forceReverification, "forceReverification");
        this.resetFactors = Objects.requireNonNull(resetFactors, "resetFactors");
        this.verification = Objects.requireNonNull(verification, "verification");
        this.carry = Objects.requireNonNull(carry, "carry");
        this.lookup = Objects.requireNonNull(lookup, "lookup");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("security")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.literal("status")
                        .executes(ctx -> usage(ctx, SecurityMessageKey.SECURITY_ADMIN_USAGE))
                        .then(CommandSuggestions.playerArgument("player").executes(this::status)))
                .then(Commands.literal("force")
                        .requires(Gate.permission(FORCE_PERMISSION))
                        .executes(ctx -> usage(ctx, SecurityMessageKey.SECURITY_ADMIN_FORCE_USAGE))
                        .then(CommandSuggestions.playerArgument("player").executes(this::force)))
                .then(Commands.literal("reset")
                        .requires(Gate.permission(RESET_PERMISSION))
                        .executes(ctx -> usage(ctx, SecurityMessageKey.SECURITY_ADMIN_RESET_USAGE))
                        .then(CommandSuggestions.playerArgument("player")
                                .executes(ctx -> reset(ctx, FactorScope.ALL))
                                .then(Commands.argument("factor", Args.token())
                                        .suggests(CommandSuggestions.fromStrings(() -> SCOPES))
                                        .executes(this::resetScoped))))
                .then(Commands.literal("forget-proxy")
                        .requires(Gate.permission(RESET_PERMISSION))
                        .executes(this::forgetProxy))
                .executes(ctx -> usage(ctx, SecurityMessageKey.SECURITY_ADMIN_USAGE))
                .build();
    }

    @Override
    public String description() {
        return "/security status, force or reset a player's second factors, or forget the proxy plugin.";
    }

    private int usage(CommandContext<CommandSourceStack> ctx, MessageKey key) {
        reply(Sender.audience(ctx.getSource()), key);
        return Command.SINGLE_SUCCESS;
    }

    private int status(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String name = ctx.getArgument("player", String.class);
        scheduler.async(() -> onTarget(sender, name, target -> {
            TwoFactorRegistration registration = repository.find(target.uuid()).orElse(null);
            Map<String, String> who = Map.of("player", target.name());
            notifySender(sender, SecurityMessageKey.SECURITY_ADMIN_STATUS_HEADER, who);
            if (registration == null || !registration.hasAnyFactor()) {
                notifySender(sender, SecurityMessageKey.SECURITY_ADMIN_STATUS_NONE, who);
                return;
            }
            if (registration.totpEnabled()) {
                notifySender(sender, SecurityMessageKey.SECURITY_ADMIN_STATUS_TOTP, who);
            }
            if (registration.pinSet()) {
                notifySender(sender, SecurityMessageKey.SECURITY_ADMIN_STATUS_PIN, who);
            }
        }));
        return Command.SINGLE_SUCCESS;
    }

    private int force(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String name = ctx.getArgument("player", String.class);
        String operator = sender.getName();
        scheduler.async(() -> onTarget(sender, name, target -> {
            if (forceReverification.force(target.uuid()) == ForceResult.NOT_ENROLLED) {
                notifySender(
                        sender, SecurityMessageKey.SECURITY_ADMIN_FORCE_NOT_ENROLLED, Map.of("player", target.name()));
                return;
            }
            verification.forceReverify(target, operator);
            notifySender(sender, SecurityMessageKey.SECURITY_ADMIN_FORCE_DONE, Map.of("player", target.name()));
        }));
        return Command.SINGLE_SUCCESS;
    }

    private int forgetProxy(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        scheduler.async(() -> {
            carry.forgetProxy();
            log.info("event=security_proxy_forgotten operator={}", sender.getName());
            notifySender(sender, SecurityMessageKey.SECURITY_ADMIN_PROXY_FORGOTTEN, Map.of());
        });
        return Command.SINGLE_SUCCESS;
    }

    private int resetScoped(CommandContext<CommandSourceStack> ctx) {
        String raw = ctx.getArgument("factor", String.class);
        return reset(ctx, scopeOf(raw));
    }

    private int reset(CommandContext<CommandSourceStack> ctx, FactorScope scope) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String name = ctx.getArgument("player", String.class);
        String scopeName = scope.name().toLowerCase(Locale.ROOT);
        String operator = sender.getName();
        scheduler.async(() -> onTarget(sender, name, target -> {
            Map<String, String> placeholders = Map.of("player", target.name(), "factor", scopeName);
            if (resetFactors.reset(target.uuid(), scope) == ResetResult.NOTHING_TO_RESET) {
                notifySender(sender, SecurityMessageKey.SECURITY_ADMIN_RESET_NOTHING, placeholders);
                return;
            }
            log.info("event=security_factor_reset operator={} target={} scope={}", operator, target.name(), scopeName);
            verification.onAccessRevoked(target, operator);
            notifySender(sender, SecurityMessageKey.SECURITY_ADMIN_RESET_DONE, placeholders);
        }));
        return Command.SINGLE_SUCCESS;
    }

    private void onTarget(CommandSender sender, String name, Consumer<PlayerRef> action) {
        NameMatch match = lookup.matchByName(name);
        Optional<PlayerRef> target = match.player();
        if (target.isEmpty()) {
            MessageLine miss = match.miss(SharedMessageKey.COMMAND_UNKNOWN_PLAYER, Map.of("player", name));
            notifySender(sender, miss.key(), miss.args());
            return;
        }
        action.accept(target.get());
    }

    private static FactorScope scopeOf(String raw) {
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "totp" -> FactorScope.TOTP;
            case "pin" -> FactorScope.PIN;
            default -> FactorScope.ALL;
        };
    }
}
