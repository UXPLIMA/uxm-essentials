package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.economy.adapter.outbound.BaltopSnapshots;
import com.uxplima.uxmessentials.economy.application.EconomyNotifier;
import com.uxplima.uxmessentials.economy.application.port.BaltopRow;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BaltopMenu {

    public static final String SPEC_ID = "economy-baltop";

    private static final String SPEC_RESOURCE = "modules/economy/gui/economy-baltop.conf";

    private static final int TOP_LIMIT = 100;

    private final Menus menus;
    private final BaltopSnapshots snapshots;
    private final EconomyNotifier notifier;

    public BaltopMenu(Menus menus, BaltopSnapshots snapshots, EconomyNotifier notifier) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.snapshots = Objects.requireNonNull(snapshots, "snapshots");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("economy:baltop", this::rows);
        MenuText.text(bindings, "baltop_currency", ctx -> subject(ctx).plural());
        MenuText.text(
                bindings, "baltop_rank", ctx -> Integer.toString(entry(ctx).rank()));
        MenuText.text(bindings, "baltop_player", ctx -> entry(ctx).row().owner().name());
        MenuText.text(
                bindings,
                "baltop_amount",
                ctx -> notifier.amount(entry(ctx).row().balance()));
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer, Currency currency) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(currency, "currency");
        menus.open(viewer, SPEC_ID, currency);
    }

    private List<RankedRow> rows(MenuContext ctx) {
        List<BaltopRow> top = snapshots.top(subject(ctx), TOP_LIMIT);
        List<RankedRow> ranked = new ArrayList<>(top.size());
        for (int i = 0; i < top.size(); i++) {
            ranked.add(new RankedRow(i + 1, top.get(i)));
        }
        return ranked;
    }

    private Currency subject(MenuContext ctx) {
        return ctx.subject(Currency.class);
    }

    private RankedRow entry(MenuContext ctx) {
        return ctx.entry(RankedRow.class);
    }

    public record RankedRow(int rank, BaltopRow row) {

        public RankedRow {
            Objects.requireNonNull(row, "row");
        }
    }
}
