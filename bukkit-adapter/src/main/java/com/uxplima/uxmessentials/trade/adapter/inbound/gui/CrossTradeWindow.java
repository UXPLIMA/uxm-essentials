package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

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
import com.uxplima.uxmessentials.trade.domain.TradeMessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.providers.ContentRegions;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class CrossTradeWindow {

    static final String SPEC_ID = "trade-cross";
    static final String SPEC_RESOURCE = "modules/trade/gui/trade-cross.conf";
    static final String OFFER_REGION = "trade:cross-offer";

    private static final int ROWS = 6;

    private final Messages messages;
    private final Menus menus;
    private final MenuSpec spec;
    private final List<Integer> offerSlots;

    public CrossTradeWindow(Messages messages, Menus menus, Path dataFolder, Logger log) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.spec = MenuSpecs.loadOrBundled(
                SPEC_RESOURCE, Objects.requireNonNull(dataFolder, "dataFolder"), ROWS, EngineLog.of(log));
        this.offerSlots = ContentRegions.slots(spec, OFFER_REGION, SPEC_RESOURCE);
    }

    int perSide() {
        return offerSlots.size();
    }

    int offerSlot(int k) {
        return offerSlots.get(k);
    }

    void register(MenuBindings bindings, CrossServerTradeView view) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(view, "view");
        MenuText.markup(
                bindings,
                "trade_cross_title",
                ctx -> messages.resolve(
                        BukkitRefs.toRef(ctx.viewer()),
                        TradeMessageKey.TRADE_WINDOW_TITLE,
                        Map.of("player", holder(ctx).remote().name())));
        bindings.action("trade:cross-confirm", action -> view.confirm(action.subject(CrossTradeHolder.class)));
        bindings.content(OFFER_REGION, new CrossTradeOfferContent(view, perSide()));
        menus.registerSpec(SPEC_ID, spec);
    }

    void open(CrossTradeHolder holder) {
        LivePlayers.of(holder.local()).ifPresent(viewer -> menus.open(viewer, SPEC_ID, holder));
    }

    Optional<Inventory> live(PlayerRef viewer) {
        return LivePlayers.of(viewer).flatMap(live -> menus.openWindow(live, SPEC_ID));
    }

    @Nullable ItemStack[] readOffer(Inventory inv) {
        return ContentRegions.read(inv, offerSlots);
    }

    void clearOffer(Inventory inv) {
        ContentRegions.clear(inv, offerSlots);
    }

    static CrossTradeHolder holder(MenuContext ctx) {
        return ctx.subject(CrossTradeHolder.class);
    }
}
