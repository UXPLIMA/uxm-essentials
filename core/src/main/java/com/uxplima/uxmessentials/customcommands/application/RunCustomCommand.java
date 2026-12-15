package com.uxplima.uxmessentials.customcommands.application;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.customcommands.application.port.ActionRunner;
import com.uxplima.uxmessentials.customcommands.application.port.CommandFee;
import com.uxplima.uxmessentials.customcommands.application.port.RequirementCheck;
import com.uxplima.uxmessentials.customcommands.application.port.RunFeedback;
import com.uxplima.uxmessentials.customcommands.domain.ChainArguments;
import com.uxplima.uxmessentials.customcommands.domain.ChainDepth;
import com.uxplima.uxmessentials.customcommands.domain.CommandLineArguments;
import com.uxplima.uxmessentials.customcommands.domain.CustomCommand;
import com.uxplima.uxmessentials.customcommands.domain.CustomCommandId;
import com.uxplima.uxmessentials.shared.application.ledger.CooldownTiers;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Warmups;
import com.uxplima.uxmessentials.shared.application.port.Warmups.WarmupHandle;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.Nullable;

public final class RunCustomCommand {

    public static final String COOLDOWN_BYPASS = ContentPermissions.CUSTOMCOMMAND_COOLDOWN_BYPASS;

    public static final String COST_BYPASS = ContentPermissions.CUSTOMCOMMAND_COST_BYPASS;

    public static final String WARMUP_FEATURE = "customcommand";

    private final Permissions permissions;
    private final Cooldowns cooldowns;
    private final Warmups warmups;
    private final ActionRunner actions;
    private final RequirementCheck requirements;
    private final CommandFee fee;
    private final FeeBackendPolicy onBackendMissing;
    private final RunFeedback feedback;
    private final ChainDepth depth;
    private final Logger log;
    private final AtomicBoolean backendMissing = new AtomicBoolean();

    private final ConcurrentHashMap<UUID, WarmupHandle> warmingUp = new ConcurrentHashMap<>();

    public RunCustomCommand(
            Permissions permissions,
            Cooldowns cooldowns,
            Warmups warmups,
            ActionRunner actions,
            RequirementCheck requirements,
            CommandFee fee,
            FeeBackendPolicy onBackendMissing,
            RunFeedback feedback,
            ChainDepth depth,
            Logger log) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.warmups = Objects.requireNonNull(warmups, "warmups");
        this.actions = Objects.requireNonNull(actions, "actions");
        this.requirements = Objects.requireNonNull(requirements, "requirements");
        this.fee = Objects.requireNonNull(fee, "fee");
        this.onBackendMissing = Objects.requireNonNull(onBackendMissing, "onBackendMissing");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
        this.depth = Objects.requireNonNull(depth, "depth");
        this.log = Objects.requireNonNull(log, "log");
    }

    public static String cooldownLabel(CustomCommandId id) {
        Objects.requireNonNull(id, "id");
        return "customcommand." + id.value();
    }

    public RunOutcome run(CustomCommand command, PlayerRef actor, boolean console, Map<String, String> arguments) {
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(arguments, "arguments");
        RunOutcome refused = senderGates(command, actor, console);
        if (refused != null) {
            return report(actor, command, refused);
        }
        Optional<CommandLineArguments.Refusal> unfit = CommandLineArguments.refused(command, arguments);
        if (unfit.isPresent()) {
            return report(
                    actor,
                    command,
                    new RunOutcome.ArgumentRefused(
                            unfit.get().argument(), unfit.get().text()));
        }
        if (!depth.enter(actor.uuid())) {
            log.warn(
                    "custom command '{}' called itself past the allowed depth",
                    command.id().value());
            return report(actor, command, new RunOutcome.DepthExceeded());
        }
        AtomicBoolean holding = new AtomicBoolean(true);
        Runnable release = () -> {
            if (holding.compareAndSet(true, false)) {
                depth.exit(actor.uuid());
            }
        };
        try {
            RunOutcome blocked = stateGates(command, actor, arguments, false);
            if (blocked != null) {
                return report(actor, command, blocked);
            }
            if (command.warmup().isZero()) {
                return report(actor, command, finish(command, actor, arguments));
            }
            release.run();
            AtomicReference<RunOutcome> ended = new AtomicReference<>();
            beginWarmup(command, actor, arguments, ended);
            RunOutcome already = ended.get();
            return already != null ? already : report(actor, command, new RunOutcome.WarmupStarted(command.warmup()));
        } finally {
            release.run();
        }
    }

    public RunOutcome dryRun(CustomCommand command, PlayerRef actor, boolean console) {
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(actor, "actor");
        RunOutcome refused = senderGates(command, actor, console);
        if (refused != null) {
            return refused;
        }
        RunOutcome blocked = stateGates(command, actor, Map.of(), true);
        if (blocked != null) {
            return blocked;
        }
        if (!charged(command, actor)) {
            return new RunOutcome.Ok();
        }
        if (!fee.available()) {
            return onBackendMissing == FeeBackendPolicy.DENY ? new RunOutcome.FeeBackendMissing() : new RunOutcome.Ok();
        }
        return fee.canAfford(actor, command.cost()) ? new RunOutcome.Ok() : new RunOutcome.CannotAfford(command.cost());
    }

    private @Nullable RunOutcome senderGates(CustomCommand command, PlayerRef actor, boolean console) {
        if (console && !command.consoleAllowed()) {
            return new RunOutcome.ConsoleDenied();
        }
        if (console) {
            return null;
        }
        if (command.permission().isPresent()
                && !permissions.has(actor, command.permission().get())) {
            return new RunOutcome.NoPermission();
        }
        return null;
    }

    private @Nullable RunOutcome stateGates(
            CustomCommand command, PlayerRef actor, Map<String, String> arguments, boolean dry) {
        if (!requirements.passes(actor, command.requirements(), arguments)) {
            if (!dry && !command.requirementDeny().isEmpty()) {
                actions.run(actor, command.requirementDeny(), ChainArguments.of(command, arguments));
            }
            return new RunOutcome.RequirementsFailed();
        }
        if (!waits(command, actor)) {
            return null;
        }
        return cooldowns
                .checkLabel(actor, cooldownLabel(command.id()))
                .asError()
                .<RunOutcome>map(RunOutcome.OnCooldown::new)
                .orElse(null);
    }

    private boolean waits(CustomCommand command, PlayerRef actor) {
        if (permissions.has(actor, COOLDOWN_BYPASS)) {
            return false;
        }
        return !command.cooldown().isZero()
                || CooldownTiers.labelWaitSeconds(permissions, actor, cooldownLabel(command.id()), 0L) > 0;
    }

    private void beginWarmup(
            CustomCommand command, PlayerRef actor, Map<String, String> arguments, AtomicReference<RunOutcome> ended) {
        UUID who = actor.uuid();
        WarmupHandle earlier = warmingUp.remove(who);
        if (earlier != null) {
            earlier.supersede();
        }
        AtomicReference<WarmupHandle> self = new AtomicReference<>();
        Runnable forget = () -> {
            WarmupHandle started = self.get();
            if (started != null) {
                warmingUp.remove(who, started);
            }
        };
        Warmups.WarmupKind kind =
                new Warmups.WarmupKind(WARMUP_FEATURE, command.warmup().toSeconds());
        WarmupHandle handle = warmups.begin(
                actor,
                kind,
                () -> {
                    forget.run();
                    ended.set(report(actor, command, finishAfterWarmup(command, actor, arguments)));
                },
                () -> {
                    forget.run();
                    ended.set(report(actor, command, new RunOutcome.WarmupCancelled()));
                },
                () -> {
                    forget.run();
                    ended.set(report(actor, command, new RunOutcome.WarmupReplaced()));
                });
        self.set(handle);
        remember(who, handle);
    }

    private void remember(UUID who, WarmupHandle handle) {
        if (handle.isComplete() || handle.isCancelled()) {
            return;
        }
        WarmupHandle previous = warmingUp.put(who, handle);
        if (previous != null && previous != handle) {
            previous.supersede();
        }
        if (handle.isComplete() || handle.isCancelled()) {
            warmingUp.remove(who, handle);
        }
    }

    private RunOutcome finishAfterWarmup(CustomCommand command, PlayerRef actor, Map<String, String> arguments) {
        if (!depth.enter(actor.uuid())) {
            log.warn(
                    "custom command '{}' finished its warmup past the allowed depth",
                    command.id().value());
            return new RunOutcome.DepthExceeded();
        }
        try {
            return finish(command, actor, arguments);
        } finally {
            depth.exit(actor.uuid());
        }
    }

    private RunOutcome finish(CustomCommand command, PlayerRef actor, Map<String, String> arguments) {
        RunOutcome unpaid = charged(command, actor) ? pay(command, actor) : null;
        if (unpaid != null) {
            return unpaid;
        }
        if (waits(command, actor)) {
            cooldowns.stampLabel(actor, cooldownLabel(command.id()), command.cooldown());
        }
        actions.run(actor, command.actions(), ChainArguments.of(command, arguments));
        return new RunOutcome.Ok();
    }

    private @Nullable RunOutcome pay(CustomCommand command, PlayerRef actor) {
        if (!backendAnswers()) {
            return onBackendMissing == FeeBackendPolicy.DENY ? new RunOutcome.FeeBackendMissing() : null;
        }
        if (!fee.canAfford(actor, command.cost()) || !fee.charge(actor, command.cost())) {
            return new RunOutcome.CannotAfford(command.cost());
        }
        return null;
    }

    private boolean backendAnswers() {
        boolean available = fee.available();
        if (!available && backendMissing.compareAndSet(false, true)) {
            if (onBackendMissing == FeeBackendPolicy.DENY) {
                log.warn("the currency backend for custom command costs is missing; priced custom commands are"
                        + " refused until it returns (on-backend-missing = deny)");
            } else {
                log.warn("the currency backend for custom command costs is missing; priced custom commands run for"
                        + " free until it returns (on-backend-missing = allow)");
            }
        } else if (available && backendMissing.compareAndSet(true, false)) {
            log.info("the currency backend for custom command costs is available again; priced custom commands"
                    + " charge their cost again");
        }
        return available;
    }

    private boolean charged(CustomCommand command, PlayerRef actor) {
        return command.charged() && !permissions.has(actor, COST_BYPASS);
    }

    private RunOutcome report(PlayerRef actor, CustomCommand command, RunOutcome outcome) {
        feedback.report(actor, command, outcome);
        return outcome;
    }

    public static Warmups.WarmupKind warmupKind(Duration warmup) {
        Objects.requireNonNull(warmup, "warmup");
        return new Warmups.WarmupKind(WARMUP_FEATURE, warmup.toSeconds());
    }
}
