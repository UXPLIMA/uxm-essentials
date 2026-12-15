package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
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
public final class TradeWindow {

    static final String SPEC_ID = "trade";
    static final String SPEC_RESOURCE = "modules/trade/gui/trade.conf";
    static final String OFFER_REGION = "trade:offer";
    static final String MIRROR_REGION = "trade:mirror";

    private static final int ROWS = 6;

    private final Messages messages;
    private final Menus menus;
    private final MenuSpec spec;
    private final List<Integer> offerSlots;
    private final List<Integer> mirrorSlots;

    private final List<String> currencies;

    public TradeWindow(Messages messages, Menus menus, List<String> currencies, Path dataFolder, Logger log) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.currencies = List.copyOf(Objects.requireNonNull(currencies, "currencies"));
        this.spec = MenuSpecs.loadOrBundled(
                SPEC_RESOURCE, Objects.requireNonNull(dataFolder, "dataFolder"), ROWS, EngineLog.of(log));
        this.offerSlots = ContentRegions.slots(spec, OFFER_REGION, SPEC_RESOURCE);
        this.mirrorSlots = ContentRegions.slots(spec, MIRROR_REGION, SPEC_RESOURCE);
        if (offerSlots.size() != mirrorSlots.size()) {
            throw new IllegalStateException(SPEC_RESOURCE + ": the '" + OFFER_REGION + "' and '" + MIRROR_REGION
                    + "' regions must declare the same number of slots, so that every staked item has a slot the "
                    + "other player can see it in (found " + offerSlots.size() + " and " + mirrorSlots.size() + ")");
        }
    }

    int perSide() {
        return offerSlots.size();
    }

    int offerSlot(int k) {
        return offerSlots.get(k);
    }

    int mirrorSlot(int k) {
        return mirrorSlots.get(k);
    }

    boolean moneyEnabled() {
        return !currencies.isEmpty();
    }

    int currencyCount() {
        return currencies.size();
    }

    String currencyAt(int index) {
        return currencies.get(Math.floorMod(index, currencies.size()));
    }

    void register(MenuBindings bindings, TradeView view, List<Material> blacklist) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(view, "view");
        registerText(bindings, view);
        registerState(bindings, view);
        registerActions(bindings, view);
        bindings.content(OFFER_REGION, new TradeOfferContent(view, blacklist));
        bindings.content(MIRROR_REGION, new TradeMirrorContent(view));
        menus.registerSpec(SPEC_ID, spec);
    }

    private void registerText(MenuBindings bindings, TradeView view) {
        MenuText.markup(
                bindings,
                "trade_title",
                ctx -> text(
                        ctx,
                        TradeMessageKey.TRADE_WINDOW_TITLE,
                        Map.of("player", holder(ctx).counterpart().name())));
        MenuText.markup(
                bindings,
                "trade_money_name",
                ctx -> text(
                        ctx, TradeMessageKey.TRADE_WINDOW_MONEY, Map.of("currency", selectedCurrency(holder(ctx)))));
        MenuText.markup(bindings, "trade_money_lore", ctx -> ownMoneyLore(ctx, view));
        MenuText.markup(
                bindings,
                "trade_experience_lore",
                ctx -> experienceLine(ctx, view.experienceStaked(holder(ctx), true)));
        MenuText.markup(bindings, "trade_partner_money_lore", ctx -> partnerMoneyLore(ctx, view));
        MenuText.markup(
                bindings,
                "trade_partner_experience_lore",
                ctx -> experienceLine(ctx, view.experienceStaked(holder(ctx), false)));
    }

    private void registerState(MenuBindings bindings, TradeView view) {
        bindings.condition("trade:money-enabled", (ctx, args) -> moneyEnabled());
        bindings.condition("trade:confirmed", (ctx, args) -> view.hasConfirmed(holder(ctx), true));
        bindings.condition("trade:awaiting", (ctx, args) -> !view.hasConfirmed(holder(ctx), true));
        bindings.condition("trade:partner-confirmed", (ctx, args) -> view.hasConfirmed(holder(ctx), false));
        bindings.condition("trade:partner-awaiting", (ctx, args) -> !view.hasConfirmed(holder(ctx), false));
    }

    private void registerActions(MenuBindings bindings, TradeView view) {
        bindings.action("trade:confirm", action -> view.confirm(action.subject(TradeHolder.class)));
        bindings.action("trade:money", action -> view.promptMoney(action.player(), action.subject(TradeHolder.class)));
        bindings.action("trade:money-cycle", action -> view.cycleCurrency(action.subject(TradeHolder.class)));
        bindings.action(
                "trade:experience",
                action -> view.promptExperience(action.player(), action.subject(TradeHolder.class)));
    }

    void open(TradeHolder holder) {
        LivePlayers.of(holder.viewer()).ifPresent(viewer -> menus.open(viewer, SPEC_ID, holder));
    }

    void redraw(PlayerRef viewer) {
        LivePlayers.of(viewer).ifPresent(live -> menus.redraw(live, SPEC_ID));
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

    List<@Nullable ItemStack> painted(@Nullable ItemStack @Nullable [] offer) {
        return ContentRegions.copies(offer, perSide());
    }

    private String ownMoneyLore(MenuContext ctx, TradeView view) {
        TradeHolder holder = holder(ctx);
        String currency = selectedCurrency(holder);
        List<String> lines = new ArrayList<>();
        lines.add(moneyLine(ctx, currency, view.moneyStaked(holder, true).getOrDefault(currency, BigDecimal.ZERO)));
        if (currencies.size() > 1) {
            lines.add(text(ctx, TradeMessageKey.TRADE_WINDOW_MONEY_CYCLE, Map.of()));
        }
        return String.join("\n", lines);
    }

    private String partnerMoneyLore(MenuContext ctx, TradeView view) {
        Map<String, BigDecimal> staked = view.moneyStaked(holder(ctx), false);
        List<String> lines = new ArrayList<>();
        for (String currency : currencies) {
            lines.add(moneyLine(ctx, currency, staked.getOrDefault(currency, BigDecimal.ZERO)));
        }
        return String.join("\n", lines);
    }

    private String moneyLine(MenuContext ctx, String currency, BigDecimal amount) {
        return text(
                ctx,
                TradeMessageKey.TRADE_WINDOW_MONEY_AMOUNT,
                Map.of("currency", currency, "amount", amount.toPlainString()));
    }

    private String experienceLine(MenuContext ctx, long amount) {
        return text(ctx, TradeMessageKey.TRADE_WINDOW_EXPERIENCE_AMOUNT, Map.of("amount", Long.toString(amount)));
    }

    private String selectedCurrency(TradeHolder holder) {
        return moneyEnabled() ? currencyAt(holder.selectedCurrency()) : "";
    }

    private String text(MenuContext ctx, TradeMessageKey key, Map<String, String> placeholders) {
        return messages.resolve(BukkitRefs.toRef(ctx.viewer()), key, placeholders);
    }

    static TradeHolder holder(MenuContext ctx) {
        return ctx.subject(TradeHolder.class);
    }
}
