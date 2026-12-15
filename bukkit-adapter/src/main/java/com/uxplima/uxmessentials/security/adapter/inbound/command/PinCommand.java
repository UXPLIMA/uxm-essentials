package com.uxplima.uxmessentials.security.adapter.inbound.command;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.security.application.ChangePin;
import com.uxplima.uxmessentials.security.application.PinChangeResult;
import com.uxplima.uxmessentials.security.application.PinRemoveResult;
import com.uxplima.uxmessentials.security.application.PinSetResult;
import com.uxplima.uxmessentials.security.application.RemovePin;
import com.uxplima.uxmessentials.security.application.SecurityConfig;
import com.uxplima.uxmessentials.security.application.SetPin;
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
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PinCommand extends SecurityCommandSupport implements CommandRegistration {

    public static final String PERMISSION = EnforcementPermissions.SECURITY_PIN;

    private final SetPin setPin;
    private final ChangePin changePin;
    private final RemovePin removePin;
    private final TwoFactorRepository repository;
    private final SecurityConfig.TwoFactorSettings settings;
    private final SelfLock selfLock;
    private final Clock clock;

    public PinCommand(
            SetPin setPin,
            ChangePin changePin,
            RemovePin removePin,
            TwoFactorRepository repository,
            SecurityConfig.TwoFactorSettings settings,
            SelfLock selfLock,
            Clock clock,
            Scheduler scheduler,
            Messages messages,
            MessageSink sink) {
        super(scheduler, messages, sink);
        this.setPin = Objects.requireNonNull(setPin, "setPin");
        this.changePin = Objects.requireNonNull(changePin, "changePin");
        this.removePin = Objects.requireNonNull(removePin, "removePin");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.selfLock = Objects.requireNonNull(selfLock, "selfLock");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("pin")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.literal("set")
                        .executes(ctx -> usage(ctx, SecurityMessageKey.SECURITY_PIN_USAGE))
                        .then(Commands.argument("pin", Args.token()).executes(this::set)))
                .then(Commands.literal("change")
                        .executes(ctx -> usage(ctx, SecurityMessageKey.SECURITY_PIN_CHANGE_USAGE))
                        .then(Commands.argument("old", Args.token())
                                .executes(ctx -> usage(ctx, SecurityMessageKey.SECURITY_PIN_CHANGE_USAGE))
                                .then(Commands.argument("new", Args.token()).executes(this::change))))
                .then(Commands.literal("remove")
                        .executes(ctx -> usage(ctx, SecurityMessageKey.SECURITY_PIN_REMOVE_USAGE))
                        .then(Commands.argument("pin", Args.token()).executes(this::remove)))
                .then(Commands.literal("lock").executes(this::lock))
                .executes(this::status)
                .build();
    }

    @Override
    public String description() {
        return "/pin set, change, remove or lock with your numeric PIN second factor.";
    }

    @FunctionalInterface
    public interface SelfLock {

        void lock(Player player, PlayerRef viewer);
    }

    private int lock(CommandContext<CommandSourceStack> ctx) {
        Player player = requirePlayer(Sender.audience(ctx.getSource()));
        if (player == null) {
            return 0;
        }
        PlayerRef who = ref(player);
        scheduler.async(() -> {
            boolean set = repository
                    .find(who.uuid())
                    .map(TwoFactorRegistration::pinSet)
                    .orElse(false);
            if (!set) {
                notify(who, SecurityMessageKey.SECURITY_PIN_LOCK_NOT_SET);
                return;
            }
            scheduler.onEntity(who, () -> {
                notify(who, SecurityMessageKey.SECURITY_PIN_LOCK_DONE);
                selfLock.lock(player, who);
            });
        });
        return Command.SINGLE_SUCCESS;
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
            boolean set = repository
                    .find(who.uuid())
                    .map(TwoFactorRegistration::pinSet)
                    .orElse(false);
            notify(who, set ? SecurityMessageKey.SECURITY_PIN_STATUS : SecurityMessageKey.SECURITY_PIN_STATUS_NONE);
        });
        return Command.SINGLE_SUCCESS;
    }

    private int set(CommandContext<CommandSourceStack> ctx) {
        Player player = enrollingPlayer(ctx);
        if (player == null) {
            return 0;
        }
        String pin = ctx.getArgument("pin", String.class);
        PlayerRef who = ref(player);
        scheduler.async(() -> deliverSet(who, setPin.set(who.uuid(), pin)));
        return Command.SINGLE_SUCCESS;
    }

    private int change(CommandContext<CommandSourceStack> ctx) {
        Player player = enrollingPlayer(ctx);
        if (player == null) {
            return 0;
        }
        String oldPin = ctx.getArgument("old", String.class);
        String newPin = ctx.getArgument("new", String.class);
        PlayerRef who = ref(player);
        scheduler.async(() -> unavailableOnFailure(
                who, () -> deliverChange(who, changePin.change(who.uuid(), oldPin, newPin, clock.instant()))));
        return Command.SINGLE_SUCCESS;
    }

    private int remove(CommandContext<CommandSourceStack> ctx) {
        Player player = requirePlayer(Sender.audience(ctx.getSource()));
        if (player == null) {
            return 0;
        }
        String pin = ctx.getArgument("pin", String.class);
        PlayerRef who = ref(player);
        scheduler.async(() -> unavailableOnFailure(
                who, () -> notify(who, removeMessage(removePin.remove(who.uuid(), pin, clock.instant())))));
        return Command.SINGLE_SUCCESS;
    }

    private @Nullable Player enrollingPlayer(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        Player player = requirePlayer(sender);
        if (player == null) {
            return null;
        }
        if (!settings.enabled() || !settings.pin()) {
            reply(sender, SecurityMessageKey.SECURITY_PIN_FEATURE_DISABLED);
            return null;
        }
        return player;
    }

    private void deliverSet(PlayerRef who, PinSetResult result) {
        switch (result) {
            case SET -> notify(who, SecurityMessageKey.SECURITY_PIN_SET);
            case ALREADY_SET -> notify(who, SecurityMessageKey.SECURITY_PIN_ALREADY_SET);
            case TOO_SHORT -> notifyTooShort(who);
            case TOO_LONG -> notifyTooLong(who);
            case NOT_NUMERIC -> notify(who, SecurityMessageKey.SECURITY_PIN_NOT_NUMERIC);
            case BLOCKED -> notify(who, SecurityMessageKey.SECURITY_PIN_BLOCKED);
        }
    }

    private void deliverChange(PlayerRef who, PinChangeResult result) {
        switch (result) {
            case CHANGED -> notify(who, SecurityMessageKey.SECURITY_PIN_CHANGED);
            case NOT_SET -> notify(who, SecurityMessageKey.SECURITY_PIN_NOT_SET);
            case INVALID_PIN -> notify(who, SecurityMessageKey.SECURITY_PIN_INVALID);
            case LOCKED_OUT -> notify(who, SecurityMessageKey.SECURITY_PIN_LOCKED_OUT);
            case TOO_SHORT -> notifyTooShort(who);
            case TOO_LONG -> notifyTooLong(who);
            case NOT_NUMERIC -> notify(who, SecurityMessageKey.SECURITY_PIN_NOT_NUMERIC);
            case BLOCKED -> notify(who, SecurityMessageKey.SECURITY_PIN_BLOCKED);
            case BUSY -> notify(who, SecurityMessageKey.SECURITY_VERIFY_UNAVAILABLE);
        }
    }

    private void notifyTooShort(PlayerRef who) {
        notify(
                who,
                SecurityMessageKey.SECURITY_PIN_TOO_SHORT,
                Map.of("min", String.valueOf(settings.pinPolicy().minLength())));
    }

    private void notifyTooLong(PlayerRef who) {
        notify(
                who,
                SecurityMessageKey.SECURITY_PIN_TOO_LONG,
                Map.of("max", String.valueOf(settings.pinPolicy().maxLength())));
    }

    private static MessageKey removeMessage(PinRemoveResult result) {
        return switch (result) {
            case REMOVED -> SecurityMessageKey.SECURITY_PIN_REMOVED;
            case NOT_SET -> SecurityMessageKey.SECURITY_PIN_NOT_SET;
            case INVALID_PIN -> SecurityMessageKey.SECURITY_PIN_INVALID;
            case LOCKED_OUT -> SecurityMessageKey.SECURITY_PIN_LOCKED_OUT;
            case BUSY -> SecurityMessageKey.SECURITY_VERIFY_UNAVAILABLE;
        };
    }
}
