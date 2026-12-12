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

/**
 * Registers the communication admin panel ({@code /communication gui}, and the communication entry on the
 * {@code /uxmess gui} hub) with the menu engine and opens it. The panel is the same four-button surface the
 * commands expose: the chat-lock toggle flips the live {@link ChatLock} the {@code /togglechat} command flips,
 * the clearchat button runs the {@code /clearchat} fan-out behind a confirm, the broadcast button captures a line
 * through the shared {@link TextInput} prompt and sends it through the same {@link BukkitAnnouncerBroadcaster} as
 * {@code /broadcast}, and the announcer button opens the read-only announcer list (the {@code /announce list}
 * surface). Two specs cover the two windows: {@code communication-admin} draws the panel and
 * {@code communication-announcer} the read-only list.
 *
 * <p>The menu holds no domain logic of its own: every action routes through a surface the commands already use.
 * Every visible string is a {@link CommunicationMessageKey}; the clearchat fan-out runs on the kernel
 * {@link Scheduler}, and the broadcast prompt's callbacks are hopped onto the viewer's region thread by the
 * {@link TextInput} seam, exactly as the original view did.
 */
@NullMarked
public final class CommunicationAdminMenu {

    /** The engine spec ids the panel and its read-only announcer list register and open under. */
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

    /** Register the bindings the two specs name and the specs themselves; called once at communication wiring time. */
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

    /** Open the admin panel for {@code viewer} (the live player resolved by the engine). */
    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        menus.open(viewer, PANEL_SPEC_ID, null);
    }

    /**
     * The chat-lock lore: what the lock does, whether it is on, and what a click does, redrawn in place after each
     * flip so the state line follows the click.
     */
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

    /**
     * Flip the live {@link ChatLock} the {@code /togglechat} command flips, then repaint the panel so the tile's
     * state line follows the click. The panel has no refresh timer, so without the repaint the tile kept the state it
     * opened with until the panel was opened again.
     */
    private void toggleChatLock(MenuActionContext ctx) {
        chatLock.toggle();
        ctx.control().refresh();
    }

    /** Confirm-gate the {@code /clearchat} fan-out; cancel reopens the panel. */
    private void confirmClearChat(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        Component title = guiText.text(viewer, CommunicationMessageKey.GUI_CLEARCHAT_CONFIRM);
        menus.confirm(ctx.viewer(), title, () -> doClearChat(player), () -> open(ctx.viewer()));
    }

    /**
     * Flush online players' chat exactly as {@code /clearchat} does. A screenful of blank lines (skipping the
     * exempt) through the {@link MessageSink}, then the cleared/by notices through the {@link Notifier},
     * each hopping to the viewer's region thread inside the sink. Package-private so the golden test can drive it.
     */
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

    /** Capture a broadcast line in chat through the shared text-input seam, then reopen the panel. */
    private void promptBroadcast(MenuActionContext ctx) {
        Player player = ctx.player();
        player.closeInventory();
        textInput.prompt(
                player,
                InputRequest.of(BROADCAST_INPUT_KEY, CommunicationMessageKey.GUI_BROADCAST_PROMPT.key()),
                this::submitBroadcast,
                () -> open(ctx.viewer()));
    }

    /**
     * Send the typed line through the broadcaster (mirroring {@code /broadcast}); a blank line is a no-op.
     * Package-private so the golden test can drive the broadcast seam without opening a live prompt.
     */
    void submitBroadcast(String raw) {
        Objects.requireNonNull(raw, "raw");
        if (!raw.isBlank()) {
            broadcaster.broadcast(raw.strip());
        }
    }

    /**
     * Open the read-only announcer list (the {@code /announce list} surface). The merged list reads the announcement store, which is a database, so it is read off the tick and the list
     * opens on the viewer's own thread holding that reading. A page turn reads the same snapshot rather than asking
     * the database again on the tick.
     */
    private void openAnnouncer(MenuActionContext ctx) {
        Player viewer = ctx.viewer();
        scheduler.async(() -> {
            Listing listing = new Listing(announcerConfig.get().announcements());
            scheduler.onEntity(BukkitRefs.toRef(viewer), () -> menus.open(viewer, ANNOUNCER_SPEC_ID, listing));
        });
    }

    /**
     * The announcement list the window was opened with. A window opened another way, an {@code open:} action in an
     * operator's own menu file, carries no reading and reads the merged config itself.
     */
    private List<Announcement> announcements(MenuContext ctx) {
        return ctx.subjectRaw()
                .filter(Listing.class::isInstance)
                .map(subject -> ((Listing) subject).announcements())
                .orElseGet(() -> announcerConfig.get().announcements());
    }

    /** The announcements as read off the tick when the list was opened. */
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
