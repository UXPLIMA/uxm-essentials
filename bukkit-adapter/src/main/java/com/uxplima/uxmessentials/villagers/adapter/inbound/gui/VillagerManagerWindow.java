package com.uxplima.uxmessentials.villagers.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.LivePlayers;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.villagers.domain.VillagersMessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.providers.ContentRegions;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VillagerManagerWindow {

    static final String SPEC_ID = "villagers-trade-manager";
    static final String SPEC_RESOURCE = "modules/villagers/gui/trade-manager.conf";
    static final String REGION = "villagers:trades";

    static final int SLOTS_PER_TRADE = 3;

    private static final int ROWS = 6;

    private final Messages messages;
    private final Menus menus;
    private final MenuSpec spec;
    private final List<Integer> slots;

    public VillagerManagerWindow(Messages messages, Menus menus, Path dataFolder, Logger log) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.spec = MenuSpecs.loadOrBundled(
                SPEC_RESOURCE, Objects.requireNonNull(dataFolder, "dataFolder"), ROWS, EngineLog.of(log));
        this.slots = ContentRegions.slots(spec, REGION, SPEC_RESOURCE);
        if (slots.isEmpty() || slots.size() % SLOTS_PER_TRADE != 0) {
            throw new IllegalStateException(SPEC_RESOURCE + ": the '" + REGION + "' region must declare a whole "
                    + "number of trades at " + SLOTS_PER_TRADE + " slots each (buy, buy, sell), but declares "
                    + slots.size() + " slots");
        }
    }

    int editableTrades() {
        return slots.size() / SLOTS_PER_TRADE;
    }

    int slotOf(int trade, int part) {
        return slots.get(trade * SLOTS_PER_TRADE + part);
    }

    static String removeActionId(int number) {
        return "villagers:remove-" + number;
    }

    public void register(MenuBindings bindings, VillagerManagerView view) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(view, "view");
        MenuText.markup(
                bindings,
                "villagers_manager_title",
                ctx -> messages.resolve(
                        BukkitRefs.toRef(ctx.viewer()),
                        VillagersMessageKey.VILLAGERS_MANAGER_TITLE,
                        Map.of("name", view.villagerLabel(ctx.subject(VillagerManagerHolder.class)))));
        bindings.condition(
                "villagers:trading-enabled",
                (ctx, args) -> !view.tradingDisabled(ctx.subject(VillagerManagerHolder.class)));
        bindings.condition(
                "villagers:trading-disabled",
                (ctx, args) -> view.tradingDisabled(ctx.subject(VillagerManagerHolder.class)));
        bindings.action(
                "villagers:toggle-trading", action -> view.toggleTrading(action.subject(VillagerManagerHolder.class)));
        for (int trade = 0; trade < editableTrades(); trade++) {
            int index = trade;
            bindings.action(
                    removeActionId(trade + 1),
                    action -> view.removeTrade(action.subject(VillagerManagerHolder.class), index));
        }
        bindings.content(REGION, new VillagerTradeContent(view, editableTrades()));
        menus.registerSpec(SPEC_ID, spec);
    }

    void open(VillagerManagerHolder holder) {
        LivePlayers.of(holder.editor()).ifPresent(editor -> menus.open(editor, SPEC_ID, holder));
    }

    void redraw(PlayerRef editor) {
        LivePlayers.of(editor).ifPresent(live -> menus.redraw(live, SPEC_ID));
    }

    Optional<Inventory> live(PlayerRef editor) {
        return LivePlayers.of(editor).flatMap(live -> menus.openWindow(live, SPEC_ID));
    }

    @Nullable ItemStack[] read(Inventory inv) {
        return ContentRegions.read(inv, slots);
    }

    void clearTrade(Inventory inv, int trade) {
        if (trade < 0 || trade >= editableTrades()) {
            return;
        }
        int first = trade * SLOTS_PER_TRADE;
        ContentRegions.clear(inv, slots.subList(first, first + SLOTS_PER_TRADE));
    }
}
