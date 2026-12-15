package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.BanEntry;
import com.uxplima.uxmessentials.moderation.domain.JailEntry;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.MuteEntry;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationActiveMenu {

    public static final String SPEC_ID = "moderation-active";

    private static final String SPEC_RESOURCE = "modules/moderation/gui/moderation-active.conf";

    private static final int PAGE_LIMIT = 50;

    private final Menus menus;
    private final Scheduler scheduler;
    private final ModerationRepository repository;
    private final PlayerLookup players;
    private final Messages messages;
    private final Clock clock;
    private final PunishmentDetailView detail;

    public ModerationActiveMenu(
            Menus menus,
            Scheduler scheduler,
            ModerationRepository repository,
            PlayerLookup players,
            Messages messages,
            Clock clock,
            PunishmentDetailView detail) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.players = Objects.requireNonNull(players, "players");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.detail = Objects.requireNonNull(detail, "detail");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("moderation:active", ctx -> subject(ctx).rows());
        bindings.condition(
                "moderation:none-active", (ctx, args) -> subject(ctx).rows().isEmpty());
        MenuText.text(bindings, "mod_active_icon", ctx -> row(ctx).icon());
        MenuText.text(bindings, "mod_active_player", ctx -> row(ctx).player());
        MenuText.markup(bindings, "mod_active_type", ctx -> row(ctx).type());
        MenuText.text(bindings, "mod_active_issuer", ctx -> row(ctx).issuer());
        MenuText.markup(bindings, "mod_active_reason", ctx -> row(ctx).reason());
        MenuText.markup(bindings, "mod_active_remaining", ctx -> row(ctx).remaining());
        bindings.action("moderation:open-detail", this::openDetail);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        scheduler.async(() -> menus.open(viewer, SPEC_ID, snapshot(BukkitRefs.toRef(viewer))));
    }

    private ActiveView snapshot(PlayerRef viewer) {
        Instant now = clock.instant();
        List<ActiveRow> rows = new ArrayList<>();
        for (BanEntry ban : repository.activeBans(now, PAGE_LIMIT)) {
            rows.add(row(viewer, ActivePunishment.ofBan(ban, name(ban.target()))));
        }
        for (MuteEntry mute : repository.activeMutes(now, PAGE_LIMIT)) {
            rows.add(row(viewer, ActivePunishment.ofMute(mute, name(mute.target()))));
        }
        for (JailEntry jail : repository.activeJails(now, PAGE_LIMIT)) {
            rows.add(row(viewer, ActivePunishment.ofJail(jail, name(jail.target()))));
        }
        return new ActiveView(rows);
    }

    private ActiveRow row(PlayerRef viewer, ActivePunishment stored) {
        ActivePunishment punishment = stored.readBy(messages, viewer);
        return new ActiveRow(
                punishment,
                icon(punishment),
                punishment.targetName(),
                catalog(viewer, punishment.kind().label()),
                punishment.issuer().name(),
                punishment
                        .reason()
                        .filter(r -> !r.isBlank())
                        .map(r -> stored.drawnReason().isPresent() ? r : StyledText.escape(r))
                        .orElse(""),
                remaining(viewer, punishment));
    }

    private void openDetail(MenuActionContext ctx) {
        detail.open(
                ctx.player(),
                BukkitRefs.toRef(ctx.viewer()),
                ctx.entry(ActiveRow.class).punishment());
    }

    private ActiveView subject(MenuContext ctx) {
        return ctx.subject(ActiveView.class);
    }

    private ActiveRow row(MenuContext ctx) {
        return ctx.entry(ActiveRow.class);
    }

    private static String icon(ActivePunishment punishment) {
        return switch (punishment.kind()) {
            case BAN -> "BARRIER";
            case MUTE -> "BOOK";
            case JAIL -> "IRON_BARS";
        };
    }

    private String remaining(PlayerRef viewer, ActivePunishment punishment) {
        if (punishment.isPermanent()) {
            return catalog(viewer, ModerationMessageKey.MOD_GUI_VALUE_PERMANENT);
        }
        Duration left = punishment
                .until()
                .map(until -> Duration.between(clock.instant(), until))
                .or(punishment::remaining)
                .orElse(Duration.ZERO);
        return SanctionDuration.readable(left.isNegative() ? Duration.ZERO : left);
    }

    private String name(java.util.UUID target) {
        return players.findByUuid(target).map(PlayerRef::name).orElseGet(target::toString);
    }

    private String catalog(PlayerRef viewer, ModerationMessageKey key) {
        return messages.resolve(viewer, key, Map.of());
    }

    public record ActiveView(List<ActiveRow> rows) {

        public ActiveView {
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }
    }

    public record ActiveRow(
            ActivePunishment punishment,
            String icon,
            String player,
            String type,
            String issuer,
            String reason,
            String remaining) {

        public ActiveRow {
            Objects.requireNonNull(punishment, "punishment");
            Objects.requireNonNull(icon, "icon");
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(issuer, "issuer");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(remaining, "remaining");
        }
    }
}
