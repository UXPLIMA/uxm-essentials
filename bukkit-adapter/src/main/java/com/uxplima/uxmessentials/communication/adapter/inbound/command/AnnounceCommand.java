package com.uxplima.uxmessentials.communication.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.communication.adapter.CommunicationSettings;
import com.uxplima.uxmessentials.communication.adapter.inbound.gui.AnnouncementEditorView;
import com.uxplima.uxmessentials.communication.adapter.outbound.AnnouncerTask;
import com.uxplima.uxmessentials.communication.adapter.outbound.BukkitAnnouncerBroadcaster;
import com.uxplima.uxmessentials.communication.application.BroadcastOptOut;
import com.uxplima.uxmessentials.communication.domain.Announcement;
import com.uxplima.uxmessentials.communication.domain.AnnouncerConfig;
import com.uxplima.uxmessentials.communication.domain.CommunicationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AnnounceCommand extends CommunicationCommandSupport implements CommandRegistration {

    private static final String PERMISSION = SocialPermissions.ANNOUNCE_ADMIN;

    private static final String EDITOR = SocialPermissions.ANNOUNCE_ADMIN_EDITOR;

    private static final String RELOAD = SocialPermissions.ANNOUNCE_ADMIN_RELOAD;

    private static final String LIST = SocialPermissions.ANNOUNCE_ADMIN_LIST;

    private static final String PREVIEW = SocialPermissions.ANNOUNCE_ADMIN_PREVIEW;

    private static final String TOGGLE = SocialPermissions.ANNOUNCE_ADMIN_TOGGLE;

    private final CommunicationSettings settings;
    private final Supplier<AnnouncerConfig> mergedConfig;
    private final BukkitAnnouncerBroadcaster broadcaster;
    private final BroadcastOptOut optOut;
    private final AnnouncerTask announcer;
    private final AnnouncementEditorView editorView;
    private final Scheduler scheduler;

    public AnnounceCommand(
            CommunicationSettings settings,
            Supplier<AnnouncerConfig> mergedConfig,
            BukkitAnnouncerBroadcaster broadcaster,
            BroadcastOptOut optOut,
            AnnouncerTask announcer,
            AnnouncementEditorView editorView,
            Scheduler scheduler,
            Messages messages) {
        super(messages);
        this.settings = Objects.requireNonNull(settings, "settings");
        this.mergedConfig = Objects.requireNonNull(mergedConfig, "mergedConfig");
        this.broadcaster = Objects.requireNonNull(broadcaster, "broadcaster");
        this.optOut = Objects.requireNonNull(optOut, "optOut");
        this.announcer = Objects.requireNonNull(announcer, "announcer");
        this.editorView = Objects.requireNonNull(editorView, "editorView");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("announce")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.literal("editor")
                        .requires(Gate.permission(EDITOR))
                        .executes(this::openEditor))
                .then(Commands.literal("reload")
                        .requires(Gate.permission(RELOAD))
                        .executes(this::reload))
                .then(Commands.literal("list").requires(Gate.permission(LIST)).executes(this::list))
                .then(Commands.literal("preview")
                        .requires(Gate.permission(PREVIEW))
                        .then(Commands.argument("id", Args.token()).executes(this::preview)))
                .then(Commands.literal("toggle")
                        .requires(Gate.permission(TOGGLE))
                        .executes(this::toggle))
                .build();
    }

    @Override
    public String description() {
        return "Manage the rotating server announcer.";
    }

    /**
     * Bare {@code /announce} opens the editor GUI: the same screen {@code /announce editor} opens. The
     * {@code GuiRootBinding} installs this on the root when the command's catalog {@code gui} flag is on (the
     * untouched default), so an operator who has not turned the flag off types {@code /announce} and lands in the
     * editor; with it off the root falls through to the usage text instead.
     */
    @Override
    public Optional<Command<CommandSourceStack>> guiRoot() {
        return Optional.of(this::openEditor);
    }

    private int openEditor(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        editorView.open(sender, BukkitRefs.toRef(sender));
        return Command.SINGLE_SUCCESS;
    }

    private int reload(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        scheduler.async(() -> {
            settings.reload();
            announcer.rearmOverrides();
            int count = settings.announcerConfig().announcementCount();
            scheduler.onGlobal(() -> feedback.send(
                    sender, CommunicationMessageKey.ANNOUNCER_RELOADED, Map.of("count", Integer.toString(count))));
        });
        return Command.SINGLE_SUCCESS;
    }

    private int list(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        scheduler.async(() -> {
            AnnouncerConfig config = mergedConfig.get();
            scheduler.onGlobal(() -> sendList(sender, config));
        });
        return Command.SINGLE_SUCCESS;
    }

    private void sendList(CommandSender sender, AnnouncerConfig config) {
        if (!config.hasAnnouncements()) {
            feedback.send(sender, CommunicationMessageKey.ANNOUNCE_LIST_EMPTY, Map.of());
            return;
        }
        feedback.send(
                sender,
                CommunicationMessageKey.ANNOUNCE_LIST_HEADER,
                Map.of("count", Integer.toString(config.announcementCount())));
        for (Announcement announcement : config.announcements()) {
            feedback.send(
                    sender,
                    CommunicationMessageKey.ANNOUNCE_LIST_ENTRY,
                    Map.of("id", announcement.id(), "channels", channels(announcement)));
        }
    }

    private int preview(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        String id = ctx.getArgument("id", String.class);
        scheduler.async(() -> {
            Optional<Announcement> found = mergedConfig.get().announcements().stream()
                    .filter(announcement -> announcement.id().equalsIgnoreCase(id))
                    .findFirst();
            scheduler.onGlobal(() -> sendPreview(sender, id, found));
        });
        return Command.SINGLE_SUCCESS;
    }

    private void sendPreview(Player sender, String id, Optional<Announcement> found) {
        if (found.isEmpty()) {
            feedback.send(sender, CommunicationMessageKey.ANNOUNCE_PREVIEW_UNKNOWN, Map.of("id", id));
            return;
        }
        broadcaster.preview(found.get(), sender);
    }

    private int toggle(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        optOut.toggle(ref(sender));
        return Command.SINGLE_SUCCESS;
    }

    private static String channels(Announcement announcement) {
        return announcement.channels().stream()
                .map(BroadcastChannel::name)
                .sorted()
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
    }
}
