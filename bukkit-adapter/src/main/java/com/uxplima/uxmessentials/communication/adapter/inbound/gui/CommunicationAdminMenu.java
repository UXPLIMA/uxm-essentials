package com.uxplima.uxmessentials.communication.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.communication.adapter.ChatLock;
import com.uxplima.uxmessentials.communication.adapter.outbound.BukkitAnnouncerBroadcaster;
import com.uxplima.uxmessentials.communication.domain.Announcement;
import com.uxplima.uxmessentials.communication.domain.AnnouncerConfig;
import com.uxplima.uxmessentials.communication.domain.CommunicationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommunicationAdminMenu {

    public static final String PANEL_SPEC_ID = "communication-admin";

    public static final String ANNOUNCER_SPEC_ID = "communication-announcer";

    private static final String PANEL_RESOURCE = "modules/communication/gui/communication-admin.conf";
    private static final String ANNOUNCER_RESOURCE = "modules/communication/gui/communication-announcer.conf";

    private static final String CLEARCHAT_EXEMPT = SocialPermissions.COMMUNICATION_CLEARCHAT_EXEMPT;
    private static final int CLEARCHAT_BLANK_LINES = 100;
    private static final String BROADCAST_INPUT_KEY = "communication.broadcast";

    private final Menus menus;
    private final GuiText guiText;
    private final Scheduler scheduler;
    private final Messages messages;
    private final ChatLock chatLock;
    private final BukkitAnnouncerBroadcaster broadcaster;
    private final Supplier<AnnouncerConfig> announcerConfig;
    private final Notifier notifier;
    private final MessageSink sink;
    private final TextInput textInput;

    public CommunicationAdminMenu(
            Menus menus,
            GuiText guiText,
            Scheduler scheduler,
            Messages messages,
            ChatLock chatLock,
            BukkitAnnouncerBroadcaster broadcaster,
            Supplier<AnnouncerConfig> announcerConfig,
            Notifier notifier,
            MessageSink sink,
            TextInput textInput) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.chatLock = Objects.requireNonNull(chatLock, "chatLock");
        this.broadcaster = Objects.requireNonNull(broadcaster, "broadcaster");
        this.announcerConfig = Objects.requireNonNull(announcerConfig, "announcerConfig");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.markup(bindings, "communication_lock_state", this::lockStateLore);
        bindings.action("communication:chat-lock", this::toggleChatLock);
        bindings.action("communication:clearchat", this::confirmClearChat);
        bindings.action("communication:broadcast", this::promptBroadcast);
        bindings.action("communication:open-announcer", this::openAnnouncer);
        bindings.action("communication:close", ctx -> ctx.player().closeInventory());
        bindings.list("communication:announcements", this::announcements);
        MenuText.text(
                bindings,
                "announcement_id",
                ctx -> ctx.entry(Announcement.class).id());
        MenuText.text(bindings, "announcement_lines", this::announcementLines);
        MenuText.text(bindings, "announcement_channels", this::announcementChannels);
        menus.registerSpec(PANEL_SPEC_ID, MenuSpecs.loadOrBundled(PANEL_RESOURCE, dataFolder, 3, EngineLog.of(log)));
        menus.registerSpec(
                ANNOUNCER_SPEC_ID, MenuSpecs.loadOrBundled(ANNOUNCER_RESOURCE, dataFolder, 3, EngineLog.of(log)));
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        menus.open(viewer, PANEL_SPEC_ID, null);
    }

    private String lockStateLore(MenuContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        String state = messages.resolve(
                viewer,
                chatLock.isLocked()
                        ? CommunicationMessageKey.GUI_VALUE_LOCKED
                        : CommunicationMessageKey.GUI_VALUE_UNLOCKED,
                Map.of());
        return messages.resolve(viewer, CommunicationMessageKey.GUI_CHAT_LOCK_LORE, Map.of("value", state));
    }

    private void toggleChatLock(MenuActionContext ctx) {
        chatLock.toggle();
        ctx.control().refresh();
    }

    private void confirmClearChat(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        Component title = guiText.text(viewer, CommunicationMessageKey.GUI_CLEARCHAT_CONFIRM);
        menus.confirm(ctx.viewer(), title, () -> doClearChat(player), () -> open(ctx.viewer()));
    }

    void doClearChat(Player actor) {
        scheduler.onGlobal(() -> {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (!viewer.hasPermission(CLEARCHAT_EXEMPT)) {
                    PlayerRef ref = BukkitRefs.toRef(viewer);
                    for (int line = 0; line < CLEARCHAT_BLANK_LINES; line++) {
                        sink.deliver(ref, "");
                    }
                    notifier.send(ref, CommunicationMessageKey.CLEARCHAT_CLEARED);
                }
            }
            notifier.send(
                    BukkitRefs.toRef(actor), CommunicationMessageKey.CLEARCHAT_BY, Map.of("player", actor.getName()));
        });
    }

    private void promptBroadcast(MenuActionContext ctx) {
        Player player = ctx.player();
        player.closeInventory();
        textInput.prompt(
                player,
                InputRequest.of(BROADCAST_INPUT_KEY, CommunicationMessageKey.GUI_BROADCAST_PROMPT.key()),
                this::submitBroadcast,
                () -> open(ctx.viewer()));
    }

    void submitBroadcast(String raw) {
        Objects.requireNonNull(raw, "raw");
        if (!raw.isBlank()) {
            broadcaster.broadcast(raw.strip());
        }
    }

    private void openAnnouncer(MenuActionContext ctx) {
        Player viewer = ctx.viewer();
        scheduler.async(() -> {
            Listing listing = new Listing(announcerConfig.get().announcements());
            scheduler.onEntity(BukkitRefs.toRef(viewer), () -> menus.open(viewer, ANNOUNCER_SPEC_ID, listing));
        });
    }

    private List<Announcement> announcements(MenuContext ctx) {
        return ctx.subjectRaw()
                .filter(Listing.class::isInstance)
                .map(subject -> ((Listing) subject).announcements())
                .orElseGet(() -> announcerConfig.get().announcements());
    }

    private record Listing(List<Announcement> announcements) {
        Listing {
            announcements = List.copyOf(announcements);
        }
    }

    private String announcementLines(MenuContext ctx) {
        return Integer.toString(ctx.entry(Announcement.class).lines().size());
    }

    private String announcementChannels(MenuContext ctx) {
        return channels(ctx.entry(Announcement.class));
    }

    private static String channels(Announcement announcement) {
        return announcement.channels().stream()
                .map(Enum::name)
                .sorted()
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
    }
}
