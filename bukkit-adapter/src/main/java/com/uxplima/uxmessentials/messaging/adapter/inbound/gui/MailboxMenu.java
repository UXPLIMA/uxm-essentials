package com.uxplima.uxmessentials.messaging.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.messaging.application.ClearMail;
import com.uxplima.uxmessentials.messaging.application.port.MailRepository;
import com.uxplima.uxmessentials.messaging.domain.MailBox;
import com.uxplima.uxmessentials.messaging.domain.MailItem;
import com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MailboxMenu {

    public static final String LIST_SPEC_ID = "messaging-mailbox";

    public static final String DETAIL_SPEC_ID = "messaging-mail-detail";

    private static final String LIST_RESOURCE = "modules/messaging/gui/messaging-mailbox.conf";
    private static final String DETAIL_RESOURCE = "modules/messaging/gui/messaging-mail-detail.conf";

    private static final int SNIPPET_LIMIT = 40;

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final Menus menus;
    private final GuiText guiText;
    private final Scheduler scheduler;
    private final MailRepository mail;
    private final ClearMail clearMail;

    public MailboxMenu(Menus menus, GuiText guiText, Scheduler scheduler, MailRepository mail, ClearMail clearMail) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.mail = Objects.requireNonNull(mail, "mail");
        this.clearMail = Objects.requireNonNull(clearMail, "clearMail");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("messaging:mail", this::items);
        bindings.condition("messaging:mail-empty", (ctx, args) -> items(ctx).isEmpty());
        MenuText.text(bindings, "mail_icon", this::icon);
        MenuText.text(bindings, "mail_sender", ctx -> mailOf(ctx).sender().name());
        MenuText.text(bindings, "mail_time", ctx -> TIME.format(mailOf(ctx).sentAt()));
        MenuText.markup(
                bindings, "mail_snippet", ctx -> snippet(mailOf(ctx).body().value()));
        MenuText.markup(bindings, "mail_message", ctx -> mailOf(ctx).body().value());
        bindings.action("messaging:read-mail", this::openDetail);
        bindings.action("messaging:clear-mail", this::confirmClear);
        bindings.action("messaging:mail-back", ctx -> open(ctx.viewer()));
        menus.registerSpec(LIST_SPEC_ID, MenuSpecs.loadOrBundled(LIST_RESOURCE, dataFolder, 6, EngineLog.of(log)));
        menus.registerSpec(DETAIL_SPEC_ID, MenuSpecs.loadOrBundled(DETAIL_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        menus.open(viewer, LIST_SPEC_ID, null);
    }

    private List<MailItem> items(MenuContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        MailBox box = mail.load(viewer);
        List<MailItem> snapshot = box.items();
        mail.markAllRead(viewer);
        return snapshot;
    }

    private String icon(MenuContext ctx) {
        return mailOf(ctx).read() ? "PAPER" : "WRITTEN_BOOK";
    }

    private MailItem mailOf(MenuContext ctx) {
        return ctx.subjectRaw().isPresent() ? ctx.subject(MailItem.class) : ctx.entry(MailItem.class);
    }

    private void openDetail(MenuActionContext ctx) {
        menus.open(ctx.viewer(), DETAIL_SPEC_ID, ctx.entry(MailItem.class));
    }

    private void confirmClear(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        Component title = guiText.text(viewer, MessagingMessageKey.GUI_MAIL_CLEAR_CONFIRM);
        menus.confirm(ctx.viewer(), title, () -> doClear(ctx.viewer()), () -> open(ctx.viewer()));
    }

    private void doClear(Player viewer) {
        scheduler.async(() -> {
            clearMail.clear(BukkitRefs.toRef(viewer));
            open(viewer);
        });
    }

    private static String snippet(String body) {
        String trimmed = body.strip();
        if (trimmed.length() <= SNIPPET_LIMIT) {
            return trimmed;
        }
        return trimmed.substring(0, SNIPPET_LIMIT) + "…";
    }
}
