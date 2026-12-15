package com.uxplima.uxmessentials.moderation.adapter.inbound.command;

import java.util.List;

import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.moderation.adapter.inbound.gui.JailGuiViews;
import com.uxplima.uxmessentials.moderation.adapter.inbound.gui.ModerationGuiViews;
import com.uxplima.uxmessentials.moderation.adapter.inbound.gui.PunishmentGuiFlow;
import com.uxplima.uxmessentials.moderation.application.Seen;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.PlayerPickerView;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.gui.input.TextInput;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ModerationCommands {

    private ModerationCommands() {}

    public static List<CommandRegistration> all(
            ModerationServices services,
            Messages messages,
            MessageSink sink,
            Scheduler scheduler,
            boolean silentByDefault,
            @Nullable PunishmentGuiFlow guiFlow,
            @Nullable ModerationGuiViews guiViews,
            @Nullable PlayerPickerView picker,
            @Nullable GuiText guiText,
            @Nullable TextInput textInput,
            @Nullable JailGuiViews jailGui) {
        return List.of(
                new MuteCommand(services, messages, sink, silentByDefault, guiFlow),
                new TempmuteCommand(services, messages, sink, silentByDefault, guiFlow),
                target(
                        "unmute",
                        EnforcementPermissions.MODERATION_UNMUTE,
                        "Lift a player's mute",
                        services,
                        messages,
                        sink,
                        (a, t) -> services.lane()
                                .lift(a, t, () -> services.unmute().unmute(a, t))),
                new JailCommand(services, messages, sink, jailGui),
                target(
                        "unjail",
                        EnforcementPermissions.MODERATION_UNJAIL,
                        "Release a jailed player",
                        services,
                        messages,
                        sink,
                        (a, t) -> services.lane()
                                .lift(a, t, () -> services.unjail().unjail(a, t))),
                new ToggleJailCommand(services, messages, sink),
                new JailsCommand(services, messages, sink, scheduler, jailGui),
                new JailedPlayersCommand(services, messages, sink, scheduler, jailGui),
                new SetJailCommand(services, messages, sink),
                new TempbanCommand(services, messages, sink, silentByDefault, guiFlow),
                new BanCommand(services, messages, sink, silentByDefault, guiFlow),
                new PunishCommand(services, messages, sink, silentByDefault),
                new UnbanCommand(services, messages, sink),
                new BanListCommand(services, messages, sink, scheduler, guiViews),
                new MuteListCommand(services, messages, sink, scheduler),
                new BanHistoryCommand(services, messages, sink, scheduler, picker, guiViews),
                new MuteHistoryCommand(services, messages, sink, scheduler),
                new HistoryCommand(services, messages, sink, scheduler),
                new StaffHistoryCommand(services, messages, sink, scheduler),
                new StaffRollbackCommand(services, messages, sink, scheduler),
                new ModStatsCommand(services, messages, sink, scheduler),
                new CheckBanCommand(services, messages, sink, scheduler, guiText, textInput),
                new CheckMuteCommand(services, messages, sink, scheduler, guiText, textInput),
                new KickCommand(services, messages, sink, silentByDefault),
                new KickallCommand(services, messages, sink),
                new WarnCommand(services, messages, sink, silentByDefault, guiFlow),
                new TempwarnCommand(services, messages, sink, silentByDefault),
                new UnwarnCommand(services, messages, sink),
                target(
                        "warns",
                        EnforcementPermissions.MODERATION_WARN,
                        "Review a player's warnings",
                        services,
                        messages,
                        sink,
                        (a, t) -> services.lane()
                                .run(a, () -> services.reviewWarns().review(a, t))),
                new SanctionCommand(services, messages, sink, scheduler),
                new BanipCommand(services, messages, sink, guiFlow),
                new TempbanipCommand(services, messages, sink),
                new UnbanipCommand(services, messages, sink),
                target(
                        "freeze",
                        EnforcementPermissions.MODERATION_FREEZE,
                        "Freeze a player in place",
                        services,
                        messages,
                        sink,
                        (a, t) -> services.lane()
                                .run(a, t, () -> services.freeze().freeze(a, t))),
                target(
                        "unfreeze",
                        EnforcementPermissions.MODERATION_FREEZE,
                        "Release a frozen player",
                        services,
                        messages,
                        sink,
                        (a, t) -> services.freeze().unfreeze(a, t)),
                target(
                        "seen",
                        EnforcementPermissions.MODERATION_SEEN,
                        "Show a player's last-seen",
                        services,
                        messages,
                        sink,
                        (a, t) -> {
                            Seen.Lookup lookup = services.seen().look(a, t);
                            scheduler.async(() -> services.seen().report(lookup));
                        }),
                target(
                        "seenip",
                        EnforcementPermissions.MODERATION_SEEN,
                        "Show a player's last IP and alts",
                        services,
                        messages,
                        sink,
                        (a, t) -> services.lane().run(a, () -> services.seen().seenIp(a, t))),
                new AltsCommand(services, messages, sink, scheduler),
                new CommandSpyCommand(services, messages, sink),
                new LockdownCommand(services, messages, sink, scheduler),
                new SudoCommand(scheduler, messages, sink));
    }

    private static SimpleTargetCommand target(
            String literal,
            String permission,
            String description,
            ModerationServices services,
            Messages messages,
            MessageSink sink,
            java.util.function.BiConsumer<
                            com.uxplima.uxmessentials.shared.domain.PlayerRef,
                            com.uxplima.uxmessentials.shared.domain.PlayerRef>
                    action) {
        return new SimpleTargetCommand(literal, permission, description, action, services, messages, sink);
    }
}
