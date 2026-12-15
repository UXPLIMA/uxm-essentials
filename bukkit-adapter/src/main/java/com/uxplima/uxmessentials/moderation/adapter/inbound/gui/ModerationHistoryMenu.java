package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.moderation.application.SanctionReasons;
import com.uxplima.uxmessentials.moderation.application.port.SanctionHistory;
import com.uxplima.uxmessentials.moderation.domain.SanctionHistoryEntry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationHistoryMenu {

    public static final String SPEC_ID = "moderation-history";

    private static final String SPEC_RESOURCE = "modules/moderation/gui/moderation-history.conf";

    private static final int PAGE_LIMIT = 50;

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final Menus menus;
    private final Scheduler scheduler;
    private final SanctionHistory history;
    private final Messages messages;

    public ModerationHistoryMenu(Menus menus, Scheduler scheduler, SanctionHistory history, Messages messages) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.history = Objects.requireNonNull(history, "history");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("moderation:history", ctx -> subject(ctx).entries());
        bindings.condition(
                "moderation:no-history", (ctx, args) -> subject(ctx).entries().isEmpty());
        MenuText.text(bindings, "mod_history_icon", ctx -> iconMaterial(entry(ctx)));
        MenuText.text(bindings, "mod_history_action", ctx -> entry(ctx).action().name());
        MenuText.text(bindings, "mod_history_issuer", ctx -> entry(ctx).actor().name());
        MenuText.markup(
                bindings,
                "mod_history_reason",
                ctx -> reason(ctx).filter(r -> !r.isBlank()).orElse(""));
        MenuText.text(bindings, "mod_history_at", ctx -> STAMP.format(entry(ctx).at()));
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer, UUID target) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        scheduler.async(() -> {
            HistoryView snapshot = new HistoryView(List.copyOf(history.recentForTarget(target, PAGE_LIMIT)));
            menus.open(viewer, SPEC_ID, snapshot);
        });
    }

    private HistoryView subject(MenuContext ctx) {
        return ctx.subject(HistoryView.class);
    }

    private SanctionHistoryEntry entry(MenuContext ctx) {
        return ctx.entry(SanctionHistoryEntry.class);
    }

    private Optional<String> reason(MenuContext ctx) {
        SanctionHistoryEntry entry = entry(ctx);
        return SanctionReasons.read(
                messages, BukkitRefs.toRef(ctx.viewer()), entry.reason().map(StyledText::escape), entry.drawnReason());
    }

    private static String iconMaterial(SanctionHistoryEntry entry) {
        return switch (entry.action()) {
            case BAN -> "BARRIER";
            case UNBAN -> "LIME_DYE";
            case MUTE -> "BOOK";
            case UNMUTE -> "WRITABLE_BOOK";
            case WARN -> "PAPER";
            case KICK -> "LEATHER_BOOTS";
        };
    }

    public record HistoryView(List<SanctionHistoryEntry> entries) {

        public HistoryView {
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
        }
    }
}
