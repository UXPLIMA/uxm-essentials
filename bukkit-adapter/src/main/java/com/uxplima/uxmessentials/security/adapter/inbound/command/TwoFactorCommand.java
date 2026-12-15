package com.uxplima.uxmessentials.security.adapter.inbound.command;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.security.application.BeginTotpEnrollment;
import com.uxplima.uxmessentials.security.application.ConfirmTotpEnrollment;
import com.uxplima.uxmessentials.security.application.DisableResult;
import com.uxplima.uxmessentials.security.application.DisableTotp;
import com.uxplima.uxmessentials.security.application.EnrollmentChallenge;
import com.uxplima.uxmessentials.security.application.SecurityConfig;
import com.uxplima.uxmessentials.security.application.TotpConfirmResult;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TwoFactorCommand extends SecurityCommandSupport implements CommandRegistration {

    public static final String PERMISSION = EnforcementPermissions.SECURITY_2FA;

    private final BeginTotpEnrollment begin;
    private final ConfirmTotpEnrollment confirm;
    private final DisableTotp disable;
    private final TwoFactorRepository repository;
    private final SecurityConfig.TwoFactorSettings settings;
    private final Clock clock;

    public TwoFactorCommand(
            BeginTotpEnrollment begin,
            ConfirmTotpEnrollment confirm,
            DisableTotp disable,
            TwoFactorRepository repository,
            SecurityConfig.TwoFactorSettings settings,
            Clock clock,
            Scheduler scheduler,
            Messages messages,
            MessageSink sink) {
        super(scheduler, messages, sink);
        this.begin = Objects.requireNonNull(begin, "begin");
        this.confirm = Objects.requireNonNull(confirm, "confirm");
        this.disable = Objects.requireNonNull(disable, "disable");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("2fa")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.literal("setup").executes(this::setup))
                .then(Commands.literal("confirm")
                        .executes(ctx -> usage(ctx, SecurityMessageKey.SECURITY_2FA_CONFIRM_USAGE))
                        .then(Commands.argument("code", Args.token()).executes(this::confirmCode)))
                .then(Commands.literal("disable")
                        .executes(ctx -> usage(ctx, SecurityMessageKey.SECURITY_2FA_DISABLE_USAGE))
                        .then(Commands.argument("code", Args.token()).executes(this::disableFactor)))
                .executes(this::status)
                .build();
    }

    @Override
    public String description() {
        return "/2fa setup, confirm <code>, or disable <code> to manage your authenticator second factor.";
    }

    @Override
    public String commandId() {
        return "twofactor";
    }

    @Override
    public String defaultName() {
        return "2fa";
    }

    @Override
    public List<String> aliases() {
        return List.of("twofactor");
    }

    private int usage(CommandContext<CommandSourceStack> ctx, MessageKey key) {
        reply(Sender.audience(ctx.getSource()), key);
        return Command.SINGLE_SUCCESS;
    }

    private int status(CommandContext<CommandSourceStack> ctx) {
        Player player = requirePlayer(Sender.audience(ctx.getSource()));
        if (player == null) {
            return 0;
        }
        PlayerRef who = ref(player);
        scheduler.async(() -> {
            boolean enrolled = repository
                    .find(who.uuid())
                    .map(TwoFactorRegistration::totpEnabled)
                    .orElse(false);
            notify(
                    who,
                    enrolled ? SecurityMessageKey.SECURITY_2FA_STATUS : SecurityMessageKey.SECURITY_2FA_STATUS_NONE);
        });
        return Command.SINGLE_SUCCESS;
    }

    private int setup(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        Player player = requirePlayer(sender);
        if (player == null) {
            return 0;
        }
        if (!settings.enabled() || !settings.totp()) {
            reply(sender, SecurityMessageKey.SECURITY_2FA_FEATURE_DISABLED);
            return 0;
        }
        PlayerRef who = ref(player);
        scheduler.async(() -> runSetup(who));
        return Command.SINGLE_SUCCESS;
    }

    private void runSetup(PlayerRef who) {
        if (repository.find(who.uuid()).map(TwoFactorRegistration::totpEnabled).orElse(false)) {
            notify(who, SecurityMessageKey.SECURITY_2FA_ALREADY_ENROLLED);
            return;
        }
        EnrollmentChallenge challenge = begin.begin(who);
        notify(who, SecurityMessageKey.SECURITY_2FA_SETUP_HEADER);
        notify(
                who,
                SecurityMessageKey.SECURITY_2FA_SETUP_SECRET,
                Map.of("secret", challenge.secret().value()));
        notify(who, SecurityMessageKey.SECURITY_2FA_SETUP_URI, Map.of("uri", challenge.otpauthUri()));
        notify(who, SecurityMessageKey.SECURITY_2FA_SETUP_HINT);
    }

    private int confirmCode(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        Player player = requirePlayer(sender);
        if (player == null) {
            return 0;
        }
        if (!settings.enabled() || !settings.totp()) {
            reply(sender, SecurityMessageKey.SECURITY_2FA_FEATURE_DISABLED);
            return 0;
        }
        String code = ctx.getArgument("code", String.class);
        PlayerRef who = ref(player);
        scheduler.async(() -> notify(who, confirmMessage(confirm.confirm(who.uuid(), code, clock.instant()))));
        return Command.SINGLE_SUCCESS;
    }

    private int disableFactor(CommandContext<CommandSourceStack> ctx) {
        Player player = requirePlayer(Sender.audience(ctx.getSource()));
        if (player == null) {
            return 0;
        }
        String code = ctx.getArgument("code", String.class);
        PlayerRef who = ref(player);
        scheduler.async(() -> unavailableOnFailure(
                who, () -> notify(who, disableMessage(disable.disable(who.uuid(), code, clock.instant())))));
        return Command.SINGLE_SUCCESS;
    }

    private static MessageKey confirmMessage(TotpConfirmResult result) {
        return switch (result) {
            case ENABLED -> SecurityMessageKey.SECURITY_2FA_ENABLED;
            case NO_PENDING -> SecurityMessageKey.SECURITY_2FA_CONFIRM_NO_PENDING;
            case INVALID_CODE -> SecurityMessageKey.SECURITY_2FA_CONFIRM_INVALID;
        };
    }

    private static MessageKey disableMessage(DisableResult result) {
        return switch (result) {
            case DISABLED -> SecurityMessageKey.SECURITY_2FA_DISABLED;
            case NOT_ENROLLED -> SecurityMessageKey.SECURITY_2FA_DISABLE_NOT_ENROLLED;
            case INVALID_CODE -> SecurityMessageKey.SECURITY_2FA_DISABLE_INVALID;
            case LOCKED_OUT -> SecurityMessageKey.SECURITY_2FA_DISABLE_LOCKED_OUT;
            case BUSY -> SecurityMessageKey.SECURITY_VERIFY_UNAVAILABLE;
        };
    }
}
