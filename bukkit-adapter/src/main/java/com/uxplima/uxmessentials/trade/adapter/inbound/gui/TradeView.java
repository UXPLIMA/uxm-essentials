package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.application.ReturnTradeItems;
import com.uxplima.uxmessentials.trade.application.TradeConfig;
import com.uxplima.uxmessentials.trade.application.TradeReceipt;
import com.uxplima.uxmessentials.trade.application.TradeSettlement;
import com.uxplima.uxmessentials.trade.application.port.TradeAudit;
import com.uxplima.uxmessentials.trade.application.port.TradeExperience;
import com.uxplima.uxmessentials.trade.domain.TradeId;
import com.uxplima.uxmessentials.trade.domain.TradeMessageKey;
import com.uxplima.uxmessentials.trade.domain.TradeSession;
import com.uxplima.uxmessentials.trade.domain.TradeSide;
import com.uxplima.uxmessentials.trade.domain.event.TradeCancelled;
import com.uxplima.uxmessentials.trade.domain.event.TradeCompleted;
import com.uxplima.uxmessentials.vaults.adapter.outbound.VaultItemCodec;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class TradeView {

    private final Messages messages;
    private final MessageSink messageSink;
    private final Scheduler scheduler;
    private final TradeWindow window;
    private final TradeSessions sessions;
    private final TradeMoneyPrompt moneyPrompt;
    private final TradeExperiencePrompt experiencePrompt;

    private final TradeSettlement settlement;

    private final TradeExperience experience;

    private final TradeAudit audit;

    private final DomainEventPublisher events;

    private final ReturnTradeItems returns;

    private final boolean auditEnabled;

    private final List<Material> blacklist;

    private final Set<UUID> promptingViewers = ConcurrentHashMap.newKeySet();

    public TradeView(
            Messages messages,
            MessageSink messageSink,
            Scheduler scheduler,
            TradeConfig config,
            TradeSessions sessions,
            TradeWindow window,
            TradeMoneyPrompt moneyPrompt,
            TradeExperiencePrompt experiencePrompt,
            TradeSettlement settlement,
            TradeExperience experience,
            TradeAudit audit,
            DomainEventPublisher events,
            ReturnTradeItems returns) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.messageSink = Objects.requireNonNull(messageSink, "messageSink");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(config, "config");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.window = Objects.requireNonNull(window, "window");
        this.moneyPrompt = Objects.requireNonNull(moneyPrompt, "moneyPrompt");
        this.experiencePrompt = Objects.requireNonNull(experiencePrompt, "experiencePrompt");
        this.settlement = Objects.requireNonNull(settlement, "settlement");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.events = Objects.requireNonNull(events, "events");
        this.returns = Objects.requireNonNull(returns, "returns");
        this.auditEnabled = config.audit();
        this.blacklist = parseBlacklist(config.itemBlacklist());
    }

    public void register(MenuBindings bindings) {
        window.register(bindings, this, blacklist);
    }

    public TradeListener newListener() {
        return new TradeListener(this);
    }

    public void open(Player a, Player b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (a.getUniqueId().equals(b.getUniqueId())
                || sessions.isTrading(a.getUniqueId())
                || sessions.isTrading(b.getUniqueId())) {
            return;
        }
        PlayerRef aRef = ref(a);
        PlayerRef bRef = ref(b);
        TradeId id = TradeId.newId();
        TradeExchange exchange = new TradeExchange(
                TradeSession.open(id, aRef, bRef),
                new TradeHolder(id, TradeSide.INITIATOR, aRef, bRef),
                new TradeHolder(id, TradeSide.PARTNER, bRef, aRef));
        sessions.register(exchange);
        for (TradeSide side : TradeSide.values()) {
            window.open(exchange.holder(side));
        }
    }

    boolean acceptsItems(TradeHolder holder) {
        TradeExchange exchange = sessions.find(holder.tradeId());
        return exchange != null && !exchange.session().state().isTerminal();
    }

    List<@Nullable ItemStack> ownOffer(TradeHolder holder) {
        return offerOf(holder, true);
    }

    List<@Nullable ItemStack> mirroredOffer(TradeHolder holder) {
        return offerOf(holder, false);
    }

    boolean hasConfirmed(TradeHolder holder, boolean own) {
        TradeExchange exchange = sessions.find(holder.tradeId());
        return exchange != null && exchange.confirmed(sideOf(holder, own));
    }

    Map<String, BigDecimal> moneyStaked(TradeHolder holder, boolean own) {
        TradeExchange exchange = sessions.find(holder.tradeId());
        return exchange == null ? Map.of() : exchange.money(sideOf(holder, own));
    }

    long experienceStaked(TradeHolder holder, boolean own) {
        TradeExchange exchange = sessions.find(holder.tradeId());
        return exchange == null ? 0L : exchange.experience(sideOf(holder, own));
    }

    private List<@Nullable ItemStack> offerOf(TradeHolder holder, boolean own) {
        TradeExchange exchange = sessions.find(holder.tradeId());
        return window.painted(exchange == null ? null : exchange.offer(sideOf(holder, own)));
    }

    private static TradeSide sideOf(TradeHolder holder, boolean own) {
        return own ? holder.side() : holder.side().other();
    }

    void scheduleSync(TradeHolder holder) {
        Objects.requireNonNull(holder, "holder");
        scheduler.onEntity(holder.viewer(), () -> syncOffer(holder));
    }

    void syncOffer(TradeHolder holder) {
        TradeExchange exchange = sessions.find(holder.tradeId());
        if (exchange == null) {
            return;
        }
        window.live(holder.viewer()).ifPresent(inv -> {
            exchange.applyOffer(holder.side(), window.readOffer(inv));
            rerender(exchange);
        });
    }

    void confirm(TradeHolder holder) {
        TradeExchange exchange = sessions.find(holder.tradeId());
        if (exchange == null) {
            return;
        }
        switch (exchange.confirm(holder.side())) {
            case COMMITTED -> commit(exchange);
            case CHANGED -> rerender(exchange);
            case IGNORED -> {}
        }
    }

    void refuseBlacklisted(TradeHolder holder) {
        PlayerRef viewer = holder.viewer();
        messageSink.deliver(viewer, messages.resolve(viewer, TradeMessageKey.TRADE_ITEM_BLACKLISTED, Map.of()));
    }

    void onWindowClosed(TradeHolder holder, List<@Nullable ItemStack> contents) {
        TradeExchange exchange = sessions.find(holder.tradeId());
        if (promptingViewers.remove(holder.viewer().uuid())) {
            if (exchange != null) {
                exchange.captureItems(holder.side(), toArray(contents));
            }
            return;
        }
        if (exchange == null) {
            return;
        }
        if (!exchange.beginCancel()) {
            exchange.freezeSide(holder.side(), toArray(contents));
            return;
        }
        exchange.captureItems(holder.side(), toArray(contents));
        finishCancel(exchange);
    }

    void promptMoney(Player player, TradeHolder holder) {
        Objects.requireNonNull(player, "player");
        TradeExchange exchange = sessions.find(holder.tradeId());
        if (!window.moneyEnabled()
                || exchange == null
                || exchange.session().state().isTerminal()) {
            return;
        }
        String currencyId = window.currencyAt(holder.selectedCurrency());
        PlayerRef viewer = holder.viewer();
        promptingViewers.add(viewer.uuid());
        moneyPrompt.prompt(
                player,
                viewer,
                currencyId,
                text -> onMoneySubmitted(holder, currencyId, text),
                () -> reopenAfterPrompt(holder));
    }

    void cycleCurrency(TradeHolder holder) {
        TradeExchange exchange = sessions.find(holder.tradeId());
        if (!window.moneyEnabled()
                || exchange == null
                || exchange.session().state().isTerminal()) {
            return;
        }
        holder.cycleCurrency(window.currencyCount());
        rerender(exchange);
    }

    private void onMoneySubmitted(TradeHolder holder, String currencyId, String text) {
        PlayerRef viewer = holder.viewer();
        TradeExchange exchange = sessions.find(holder.tradeId());
        if (exchange != null && !exchange.session().state().isTerminal()) {
            Optional<BigDecimal> amount = parseAmount(text);
            if (amount.isEmpty()) {
                messageSink.deliver(viewer, messages.resolve(viewer, TradeMessageKey.TRADE_MONEY_INVALID, Map.of()));
            } else {
                exchange.setMoney(holder.side(), currencyId, amount.get());
            }
        }
        reopenAfterPrompt(holder);
    }

    void promptExperience(Player player, TradeHolder holder) {
        Objects.requireNonNull(player, "player");
        TradeExchange exchange = sessions.find(holder.tradeId());
        if (exchange == null || exchange.session().state().isTerminal()) {
            return;
        }
        PlayerRef viewer = holder.viewer();
        promptingViewers.add(viewer.uuid());
        experiencePrompt.prompt(
                player, viewer, text -> onExperienceSubmitted(holder, text), () -> reopenAfterPrompt(holder));
    }

    private void onExperienceSubmitted(TradeHolder holder, String text) {
        PlayerRef viewer = holder.viewer();
        TradeExchange exchange = sessions.find(holder.tradeId());
        if (exchange != null && !exchange.session().state().isTerminal()) {
            Optional<Long> amount = parseExperience(text);
            if (amount.isEmpty() || amount.get() > experience.available(viewer)) {
                messageSink.deliver(
                        viewer, messages.resolve(viewer, TradeMessageKey.TRADE_EXPERIENCE_INVALID, Map.of()));
            } else {
                exchange.setExperience(holder.side(), amount.get());
            }
        }
        reopenAfterPrompt(holder);
    }

    private void reopenAfterPrompt(TradeHolder holder) {
        promptingViewers.remove(holder.viewer().uuid());
        TradeExchange exchange = sessions.find(holder.tradeId());
        if (exchange == null || exchange.session().state().isTerminal()) {
            return;
        }
        window.open(holder);
        rerender(exchange);
    }

    private static Optional<BigDecimal> parseAmount(String text) {
        try {
            BigDecimal value = new BigDecimal(text.trim());
            return value.signum() > 0 ? Optional.of(value) : Optional.empty();
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }

    private static Optional<Long> parseExperience(String text) {
        try {
            long value = Long.parseLong(text.trim());
            return value > 0 ? Optional.of(value) : Optional.empty();
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }

    private static List<Material> parseBlacklist(List<String> ids) {
        List<Material> materials = new java.util.ArrayList<>();
        for (String id : ids) {
            Material material = Material.matchMaterial(id);
            if (material != null) {
                materials.add(material);
            }
        }
        return List.copyOf(materials);
    }

    void onLeave(UUID player) {
        TradeExchange exchange = sessions.find(player);
        if (exchange != null) {
            cancel(exchange);
        }
    }

    void onQuit(Player quitter) {
        TradeExchange exchange = sessions.find(quitter.getUniqueId());
        if (exchange == null || !exchange.beginCancel()) {
            return;
        }
        exchange.markCancelled();
        sessions.remove(exchange);
        TradeSide side = exchange.participant(TradeSide.INITIATOR).uuid().equals(quitter.getUniqueId())
                ? TradeSide.INITIATOR
                : TradeSide.PARTNER;
        deliver(quitter, TradeItemCodec.stacks(exchange.offer(side)));
        deliverAndClose(exchange, side.other(), exchange.offer(side.other()));
        publishCancelled(exchange);
        notifyBoth(exchange, TradeMessageKey.TRADE_CANCELLED);
    }

    public void closeAll() {
        for (TradeExchange exchange : sessions.all()) {
            if (exchange.beginCancel() || exchange.commitGate().takeOverForStop()) {
                finishCancel(exchange);
            }
        }
    }

    private void rerender(TradeExchange exchange) {
        for (TradeSide side : TradeSide.values()) {
            window.redraw(exchange.participant(side));
        }
    }

    private void commit(TradeExchange exchange) {
        for (TradeSide side : TradeSide.values()) {
            freezeAndCapture(exchange, side);
        }
    }

    private void freezeAndCapture(TradeExchange exchange, TradeSide side) {
        TradeHolder holder = exchange.holder(side);
        PlayerRef viewer = holder.viewer();
        scheduler.onEntity(
                viewer,
                () -> {
                    window.live(viewer).ifPresent(inv -> {
                        exchange.freezeSide(side, window.readOffer(inv));
                        window.clearOffer(inv);
                    });
                    closeWindow(viewer);
                    afterFreeze(exchange, exchange.commitGate().frozen());
                },
                () -> afterFreeze(exchange, exchange.commitGate().retired()));
    }

    private void settleOffTick(TradeExchange exchange) {
        try {
            scheduler.async(() -> settleAndDeliver(exchange));
        } catch (RuntimeException refused) {
            finishCancel(exchange);
        }
    }

    private void afterFreeze(TradeExchange exchange, CommitGate.Decision decision) {
        switch (decision) {
            case SETTLE -> settleOffTick(exchange);
            case RETURN -> finishCancel(exchange);
            case WAIT -> {}
        }
    }

    private void settleAndDeliver(TradeExchange exchange) {
        sessions.remove(exchange);
        if (settlement.settle(exchange.session())) {
            giveBack(exchange, TradeSide.INITIATOR, exchange.offer(TradeSide.PARTNER));
            giveBack(exchange, TradeSide.PARTNER, exchange.offer(TradeSide.INITIATOR));
            TradeReceipt receipt = TradeReceipt.of(exchange.session());
            if (auditEnabled) {
                audit.completed(receipt);
            }
            events.publish(new TradeCompleted(
                    exchange.id(),
                    receipt.initiator(),
                    receipt.partner(),
                    receipt.initiatorItems(),
                    receipt.partnerItems(),
                    receipt.initiatorMoney(),
                    receipt.partnerMoney(),
                    receipt.initiatorExperience(),
                    receipt.partnerExperience()));
            notifyBoth(exchange, TradeMessageKey.TRADE_COMPLETED);
        } else {
            giveBack(exchange, TradeSide.INITIATOR, exchange.offer(TradeSide.INITIATOR));
            giveBack(exchange, TradeSide.PARTNER, exchange.offer(TradeSide.PARTNER));
            notifyBoth(exchange, TradeMessageKey.TRADE_INSUFFICIENT_FUNDS);
        }
    }

    private void giveBack(TradeExchange exchange, TradeSide side, @Nullable ItemStack @Nullable [] incoming) {
        PlayerRef viewer = exchange.holder(side).viewer();
        List<ItemStack> gifts = TradeItemCodec.stacks(incoming);
        if (!returns.running()) {
            keep(viewer, gifts);
            return;
        }
        scheduler.onEntity(
                viewer,
                () -> {
                    Player live = Bukkit.getPlayer(viewer.uuid());
                    if (live == null || !live.isOnline()) {
                        keep(viewer, gifts);
                        return;
                    }
                    deliver(live, gifts);
                },
                () -> keep(viewer, gifts));
    }

    private void keep(PlayerRef viewer, List<ItemStack> gifts) {
        if (!gifts.isEmpty()) {
            returns.keep(viewer, VaultItemCodec.encode(gifts.toArray(ItemStack[]::new)));
        }
    }

    private void cancel(TradeExchange exchange) {
        if (exchange.beginCancel()) {
            finishCancel(exchange);
        }
    }

    private void publishCancelled(TradeExchange exchange) {
        events.publish(new TradeCancelled(
                exchange.id(), exchange.participant(TradeSide.INITIATOR), exchange.participant(TradeSide.PARTNER)));
    }

    private void finishCancel(TradeExchange exchange) {
        exchange.markCancelled();
        sessions.remove(exchange);
        deliverAndClose(exchange, TradeSide.INITIATOR, exchange.offer(TradeSide.INITIATOR));
        deliverAndClose(exchange, TradeSide.PARTNER, exchange.offer(TradeSide.PARTNER));
        publishCancelled(exchange);
        notifyBoth(exchange, TradeMessageKey.TRADE_CANCELLED);
    }

    private void deliverAndClose(TradeExchange exchange, TradeSide side, @Nullable ItemStack @Nullable [] incoming) {
        PlayerRef viewer = exchange.holder(side).viewer();
        List<ItemStack> gifts = TradeItemCodec.stacks(incoming);
        if (!returns.running()) {
            if (scheduler.ownsEntity(viewer)) {
                window.live(viewer).ifPresent(window::clearOffer);
                closeWindow(viewer);
            }
            keep(viewer, gifts);
            return;
        }
        scheduler.onEntity(
                viewer,
                () -> {
                    window.live(viewer).ifPresent(window::clearOffer);
                    Player live = Bukkit.getPlayer(viewer.uuid());
                    if (live == null || !live.isOnline()) {
                        keep(viewer, gifts);
                        return;
                    }
                    deliver(live, gifts);
                    live.closeInventory();
                },
                () -> keep(viewer, gifts));
    }

    private void closeWindow(PlayerRef viewer) {
        Player live = Bukkit.getPlayer(viewer.uuid());
        if (live != null && live.isOnline()) {
            live.closeInventory();
        }
    }

    private void deliver(Player recipient, List<ItemStack> gifts) {
        if (gifts.isEmpty()) {
            return;
        }
        Map<Integer, ItemStack> overflow = recipient.getInventory().addItem(gifts.toArray(ItemStack[]::new));
        for (ItemStack extra : overflow.values()) {
            recipient.getWorld().dropItemNaturally(recipient.getLocation(), extra);
        }
    }

    private void notifyBoth(TradeExchange exchange, TradeMessageKey key) {
        for (TradeSide side : TradeSide.values()) {
            PlayerRef viewer = exchange.participant(side);
            messageSink.deliver(viewer, messages.resolve(viewer, key, Map.of()));
        }
    }

    private static @Nullable ItemStack[] toArray(List<@Nullable ItemStack> contents) {
        return contents.toArray(new ItemStack[0]);
    }

    private static PlayerRef ref(Player player) {
        return new PlayerRef(player.getUniqueId(), player.getName());
    }
}
