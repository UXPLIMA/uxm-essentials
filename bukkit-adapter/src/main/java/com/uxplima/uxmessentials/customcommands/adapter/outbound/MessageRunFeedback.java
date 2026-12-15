package com.uxplima.uxmessentials.customcommands.adapter.outbound;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.customcommands.application.RunOutcome;
import com.uxplima.uxmessentials.customcommands.application.port.CommandFee;
import com.uxplima.uxmessentials.customcommands.application.port.RunFeedback;
import com.uxplima.uxmessentials.customcommands.domain.CustomCommand;
import com.uxplima.uxmessentials.customcommands.domain.CustomCommandsMessageKey;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.DurationText;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public final class MessageRunFeedback implements RunFeedback {

    private final Messages messages;
    private final MessageSink sink;
    private final CommandFee fee;

    public MessageRunFeedback(Messages messages, MessageSink sink, CommandFee fee) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.fee = Objects.requireNonNull(fee, "fee");
    }

    @Override
    public void report(PlayerRef who, CustomCommand command, RunOutcome outcome) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(outcome, "outcome");
        switch (outcome) {
            case RunOutcome.Ok ignored -> {}
            case RunOutcome.ConsoleDenied ignored -> send(who, CustomCommandsMessageKey.CUSTOMCOMMAND_CONSOLE_DENIED);
            case RunOutcome.NoPermission ignored -> denyPermission(who, command);
            case RunOutcome.ArgumentRefused refused ->
                send(
                        who,
                        refused.text()
                                ? CustomCommandsMessageKey.CUSTOMCOMMAND_ARGUMENT_REFUSED_TEXT
                                : CustomCommandsMessageKey.CUSTOMCOMMAND_ARGUMENT_REFUSED,
                        Map.of("argument", refused.argument()));
            case RunOutcome.DepthExceeded ignored -> send(who, CustomCommandsMessageKey.CUSTOMCOMMAND_DEPTH_EXCEEDED);
            case RunOutcome.RequirementsFailed ignored -> requirementsFailed(who, command);
            case RunOutcome.OnCooldown onCooldown ->
                send(
                        who,
                        CustomCommandsMessageKey.CUSTOMCOMMAND_ON_COOLDOWN,
                        Map.of("time", DurationText.humanize(onCooldown.remaining())));
            case RunOutcome.WarmupStarted started -> warmupStarted(who, started);
            case RunOutcome.WarmupCancelled ignored ->
                send(who, CustomCommandsMessageKey.CUSTOMCOMMAND_WARMUP_CANCELLED);
            case RunOutcome.WarmupReplaced ignored -> send(who, CustomCommandsMessageKey.CUSTOMCOMMAND_WARMUP_REPLACED);
            case RunOutcome.FeeBackendMissing ignored ->
                send(who, CustomCommandsMessageKey.CUSTOMCOMMAND_COST_UNAVAILABLE);
            case RunOutcome.CannotAfford cannotAfford ->
                send(
                        who,
                        CustomCommandsMessageKey.CUSTOMCOMMAND_CANNOT_AFFORD,
                        Map.of("cost", fee.format(cannotAfford.cost())));
        }
    }

    private void denyPermission(PlayerRef who, CustomCommand command) {
        command.denyMessage()
                .ifPresentOrElse(
                        line -> sink.deliver(who, line),
                        () -> send(who, CustomCommandsMessageKey.CUSTOMCOMMAND_NO_PERMISSION));
    }

    private void requirementsFailed(PlayerRef who, CustomCommand command) {
        if (command.requirementDeny().isEmpty()) {
            send(who, CustomCommandsMessageKey.CUSTOMCOMMAND_REQUIREMENTS_FAILED);
        }
    }

    private void warmupStarted(PlayerRef who, RunOutcome.WarmupStarted started) {
        if (started.countdown().isZero()) {
            return;
        }
        send(
                who,
                CustomCommandsMessageKey.CUSTOMCOMMAND_WARMUP_STARTED,
                Map.of("time", DurationText.humanize(started.countdown())));
    }

    private void send(PlayerRef who, MessageKey key) {
        send(who, key, Map.of());
    }

    private void send(PlayerRef who, MessageKey key, Map<String, String> placeholders) {
        sink.deliver(who, messages.resolve(who, key, placeholders));
    }
}
