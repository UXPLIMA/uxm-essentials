package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.moderation.application.BanIp;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.moderation.domain.SeenRecord;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.DurationPickerView;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.PlayerPickerView;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PunishmentGuiFlow {

    private static final String PERMANENT = "";

    private static final String NO_DURATION = "";

    private final ModerationServices services;
    private final PlayerPickerView picker;
    private final DurationPickerView durations;
    private final PunishmentConfirmView confirm;
    private final Messages messages;
    private final MessageSink sink;

    public PunishmentGuiFlow(
            ModerationServices services,
            PlayerPickerView picker,
            DurationPickerView durations,
            PunishmentConfirmView confirm,
            Messages messages,
            MessageSink sink) {
        this.services = Objects.requireNonNull(services, "services");
        this.picker = Objects.requireNonNull(picker, "picker");
        this.durations = Objects.requireNonNull(durations, "durations");
        this.confirm = Objects.requireNonNull(confirm, "confirm");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    public void open(Player viewer, PlayerRef viewerRef, PunishmentAction action) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(viewerRef, "viewerRef");
        Objects.requireNonNull(action, "action");
        picker.open(viewer, viewerRef, pickRequest(viewer, viewerRef, action));
    }

    private PlayerPickerView.Request pickRequest(Player viewer, PlayerRef viewerRef, PunishmentAction action) {
        return new PlayerPickerView.Request(
                action.pickerTitle(),
                target -> onTargetPicked(viewer, viewerRef, action, target),
                name -> services.targets().resolveOrNeverJoined(name),
                ModerationMessageKey.UNKNOWN_TARGET);
    }

    private void onTargetPicked(Player viewer, PlayerRef viewerRef, PunishmentAction action, PlayerRef target) {
        if (action.timed()) {
            openDuration(viewer, viewerRef, action, target);
        } else {
            openConfirm(viewer, viewerRef, action, target, executor(action, NO_DURATION));
        }
    }

    private void openDuration(Player viewer, PlayerRef viewerRef, PunishmentAction action, PlayerRef target) {
        durations.open(
                viewer,
                viewerRef,
                new DurationPickerView.Request(
                        action.durationTitle().orElseThrow(),
                        DurationPickerView.defaultPresets(),
                        duration -> openConfirm(viewer, viewerRef, action, target, executor(action, duration)),
                        PunishmentGuiFlow::isTimedDuration,
                        ModerationMessageKey.MOD_GUI_DURATION_REJECT,
                        Optional.of(() -> open(viewer, viewerRef, action))));
    }

    private void openConfirm(
            Player viewer,
            PlayerRef viewerRef,
            PunishmentAction action,
            PlayerRef target,
            PunishmentAction.Executor executor) {
        confirm.open(viewer, target, action, executor, () -> open(viewer, viewerRef, action));
    }

    private static boolean isTimedDuration(String raw) {
        return SanctionDuration.parse(raw).duration().isPresent();
    }

    private PunishmentAction.Executor executor(PunishmentAction action, String duration) {
        PunishmentAction.Executor call = sanction(action, duration);
        return (actor, target, reason, silent) ->
                services.lane().run(actor, target, () -> call.execute(actor, target, reason, silent));
    }

    private PunishmentAction.Executor sanction(PunishmentAction action, String duration) {
        return switch (action) {
            case BAN -> (actor, target, reason, silent) -> services.ban().ban(actor, target, reason, silent);
            case MUTE ->
                (actor, target, reason, silent) -> services.mute().mute(actor, target, PERMANENT, reason, silent);
            case TEMPBAN ->
                (actor, target, reason, silent) -> services.tempBan().tempban(actor, target, duration, reason, silent);
            case TEMPMUTE ->
                (actor, target, reason, silent) -> services.mute().tempmute(actor, target, duration, reason, silent);
            case WARN -> (actor, target, reason, silent) -> services.warn().warn(actor, target, reason, silent);
            case BANIP -> (actor, target, reason, silent) -> banIp(actor, target, reason);
        };
    }

    private void banIp(PlayerRef actor, PlayerRef target, Optional<String> reason) {
        Optional<String> ip = services.repository().seen(target).flatMap(SeenRecord::lastIp);
        if (ip.isEmpty()) {
            sink.deliver(
                    actor, messages.resolve(actor, ModerationMessageKey.SEENIP_NO_IP, Map.of("player", target.name())));
            return;
        }
        services.banIp().banIp(actor, new BanIp.Target(ip.get(), Optional.of(target.uuid())), NO_DURATION, reason);
    }
}
