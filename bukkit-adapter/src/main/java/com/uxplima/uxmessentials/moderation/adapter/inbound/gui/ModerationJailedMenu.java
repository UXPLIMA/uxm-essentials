package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.moderation.application.Unjail;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.JailEntry;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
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
public final class ModerationJailedMenu {

    public static final String SPEC_ID = "moderation-jailed";

    private static final String SPEC_RESOURCE = "modules/moderation/gui/moderation-jailed.conf";

    private static final int PAGE_LIMIT = 50;

    private final Menus menus;
    private final Scheduler scheduler;
    private final Unjail unjail;
    private final ModerationRepository repository;
    private final PlayerLookup players;
    private final Clock clock;

    public ModerationJailedMenu(
            Menus menus,
            Scheduler scheduler,
            Unjail unjail,
            ModerationRepository repository,
            PlayerLookup players,
            Clock clock) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.unjail = Objects.requireNonNull(unjail, "unjail");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.players = Objects.requireNonNull(players, "players");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("moderation:jailed", ctx -> subject(ctx).rows());
        bindings.condition(
                "moderation:none-jailed", (ctx, args) -> subject(ctx).rows().isEmpty());
        MenuText.text(bindings, "mod_jailed_player", ctx -> row(ctx).player());
        MenuText.text(bindings, "mod_jailed_jail", ctx -> row(ctx).jail());
        MenuText.text(bindings, "mod_jailed_issuer", ctx -> row(ctx).issuer());
        MenuText.text(bindings, "mod_jailed_reason", ctx -> row(ctx).reason());
        MenuText.text(bindings, "mod_jailed_remaining", ctx -> row(ctx).remaining());
        bindings.action("moderation:release", this::release);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        scheduler.async(() -> menus.open(viewer, SPEC_ID, snapshot()));
    }

    private JailedView snapshot() {
        List<JailEntry> active = repository.activeJails(clock.instant(), PAGE_LIMIT);
        List<JailedRow> rows = new ArrayList<>(active.size());
        for (JailEntry entry : active) {
            rows.add(new JailedRow(
                    entry.target(),
                    targetName(entry),
                    entry.jail(),
                    entry.issuer().name(),
                    entry.reason().filter(r -> !r.isBlank()).orElse(""),
                    remaining(entry)));
        }
        return new JailedView(rows);
    }

    private void release(MenuActionContext ctx) {
        JailedRow row = ctx.entry(JailedRow.class);
        PlayerRef target = new PlayerRef(row.target(), row.player());
        unjail.unjail(BukkitRefs.toRef(ctx.viewer()), target);
        open(ctx.viewer());
    }

    private JailedView subject(MenuContext ctx) {
        return ctx.subject(JailedView.class);
    }

    private JailedRow row(MenuContext ctx) {
        return ctx.entry(JailedRow.class);
    }

    private String remaining(JailEntry entry) {
        if (entry.until().isEmpty() && entry.remaining().isEmpty()) {
            return "permanent";
        }
        Duration left = entry.until()
                .map(until -> Duration.between(clock.instant(), until))
                .or(entry::remaining)
                .orElse(Duration.ZERO);
        return SanctionDuration.readable(left.isNegative() ? Duration.ZERO : left);
    }

    private String targetName(JailEntry entry) {
        return players.findByUuid(entry.target())
                .map(PlayerRef::name)
                .orElseGet(() -> entry.target().toString());
    }

    public record JailedView(List<JailedRow> rows) {

        public JailedView {
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }
    }

    public record JailedRow(UUID target, String player, String jail, String issuer, String reason, String remaining) {

        public JailedRow {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(jail, "jail");
            Objects.requireNonNull(issuer, "issuer");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(remaining, "remaining");
        }
    }
}
