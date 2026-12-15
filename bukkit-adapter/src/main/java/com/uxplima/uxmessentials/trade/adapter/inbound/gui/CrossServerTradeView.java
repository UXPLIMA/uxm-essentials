package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.OnlineByName;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.adapter.outbound.TradeItemBytes;
import com.uxplima.uxmessentials.trade.application.CrossServerInvites;
import com.uxplima.uxmessentials.trade.application.CrossServerTrade;
import com.uxplima.uxmessentials.trade.application.TradeSignal;
import com.uxplima.uxmessentials.trade.application.TradeSignalType;
import com.uxplima.uxmessentials.trade.application.port.TradeBus;
import com.uxplima.uxmessentials.trade.application.port.TradePresence;
import com.uxplima.uxmessentials.trade.domain.TradeMessageKey;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class CrossServerTradeView {

    private static final Duration SWEEP_MARGIN = Duration.ofSeconds(1);

    private final Messages messages;
    private final MessageSink messageSink;
    private final Scheduler scheduler;
    private final CrossServerTrade coordinator;
    private final TradeBus bus;
    private final CrossTradeWindow window;
    private final TradeSessions localSessions;
    private final CrossServerInvites invites;
    private final PlayerLookup players;
    private final ConcurrentHashMap<UUID, CrossTradeHolder> sessions = new ConcurrentHashMap<>();

    public CrossServerTradeView(
            Messages messages,
            MessageSink messageSink,
            Scheduler scheduler,
            CrossServerTrade coordinator,
            TradeBus bus,
            CrossTradeWindow window,
            TradeSessions localSessions,
            PlayerLookup players,
            Function<TradePresence, CrossServerInvites> invites) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.messageSink = Objects.requireNonNull(messageSink, "messageSink");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.coordinator = Objects.requireNonNull(coordinator, "coordinator");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.window = Objects.requireNonNull(window, "window");
        this.localSessions = Objects.requireNonNull(localSessions, "localSessions");
        this.players = Objects.requireNonNull(players, "players");
        this.invites = Objects.requireNonNull(invites, "invites").apply(new LivePresence());
    }

    public void register(MenuBindings bindings) {
        window.register(bindings, this);
    }

    public CrossServerTradeListener newListener() {
        return new CrossServerTradeListener(this);
    }

    public boolean isTrading(UUID player) {
        return sessions.containsKey(player);
    }

    @Nullable CrossTradeHolder session(UUID player) {
        return sessions.get(player);
    }

    public void invite(Player sender, String targetName) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(targetName, "targetName");
        PlayerRef from = ref(sender);
        invites.invite(from, targetName);
        notify(from, TradeMessageKey.TRADE_CROSS_SERVER_REQUEST_SENT, Map.of("player", targetName));
        for (Duration deadline : invites.deadlines()) {
            scheduler.asyncAfter(deadline.plus(SWEEP_MARGIN), this::sweep);
        }
    }

    public boolean accept(Player target, @Nullable String inviterName) {
        Objects.requireNonNull(target, "target");
        CrossServerInvites.Answer answer = invites.accept(target.getUniqueId(), inviterName, this::claim);
        PlayerRef local = ref(target);
        switch (answer.status()) {
            case NONE -> {
                return false;
            }
            case TRADING -> notify(local, TradeMessageKey.TRADE_ALREADY_TRADING, Map.of());
            case EXPIRED -> notifyExpired(local, answered(answer));
            case MATCHED -> {
                notify(
                        local,
                        TradeMessageKey.TRADE_ACCEPTED,
                        Map.of("player", answered(answer).inviter().name()));
                scheduler.asyncAfter(CrossServerInvites.ANSWER_GRACE.plus(SWEEP_MARGIN), this::sweep);
            }
        }
        return true;
    }

    public boolean deny(Player target, @Nullable String inviterName) {
        Objects.requireNonNull(target, "target");
        CrossServerInvites.Answer answer = invites.deny(target.getUniqueId(), inviterName);
        PlayerRef local = ref(target);
        switch (answer.status()) {
            case NONE -> {
                return false;
            }
            case TRADING -> notify(local, TradeMessageKey.TRADE_ALREADY_TRADING, Map.of());
            case EXPIRED -> notifyExpired(local, answered(answer));
            case MATCHED ->
                notify(
                        local,
                        TradeMessageKey.TRADE_DENIED,
                        Map.of("player", answered(answer).inviter().name()));
        }
        return true;
    }

    public List<String> pendingInviterNames(UUID target) {
        return invites.pendingInviterNames(target);
    }

    public void onSignal(TradeSignal signal) {
        Objects.requireNonNull(signal, "signal");
        switch (signal.type()) {
            case INVITE -> scheduler.onGlobal(() -> invites.onInvite(signal).ifPresent(this::showInvite));
            case DELIVERED, NOT_FOUND, BUSY, DECLINE, ACCEPT ->
                scheduler.onGlobal(() -> invites.onReply(signal).ifPresent(this::report));
            case OPENED -> scheduler.onGlobal(() -> invites.onOpened(signal).ifPresent(this::openAccepted));
            case ABORT ->
                scheduler.onGlobal(() -> {
                    invites.onAbort(signal).ifPresent(this::report);
                    onAbort(signal);
                });
            case COMMIT -> notify(signal.to(), TradeMessageKey.TRADE_CROSS_SERVER_COMPLETED, Map.of());
            case READY -> {}
        }
    }

    private void sweep() {
        invites.expire().forEach(this::report);
        invites.expireAccepts().forEach(this::releaseAbandoned);
    }

    private void showInvite(CrossServerInvites.Incoming invite) {
        notify(
                invite.target(),
                TradeMessageKey.TRADE_CROSS_SERVER_INCOMING,
                Map.of("player", invite.inviter().name()));
    }

    private void report(CrossServerInvites.Reply reply) {
        switch (reply) {
            case CrossServerInvites.Accepted accepted -> openInviter(accepted);
            case CrossServerInvites.AcceptedWhileBusy busy -> notifyAcceptedBusy(busy.inviter(), busy.target());
            case CrossServerInvites.Denied denied ->
                notify(
                        denied.inviter(),
                        TradeMessageKey.TRADE_CROSS_SERVER_DENIED,
                        Map.of("player", denied.target().name()));
            case CrossServerInvites.Busy busy ->
                notify(
                        busy.inviter(),
                        TradeMessageKey.TRADE_TARGET_BUSY,
                        Map.of("player", busy.target().name()));
            case CrossServerInvites.NotFound notFound ->
                notify(
                        notFound.inviter(),
                        TradeMessageKey.TRADE_CROSS_SERVER_NOT_FOUND,
                        Map.of("player", notFound.targetName()));
            case CrossServerInvites.Expired expired ->
                notify(
                        expired.inviter(),
                        TradeMessageKey.TRADE_REQUEST_EXPIRED,
                        Map.of("player", expired.targetName()));
            case CrossServerInvites.CalledOff calledOff ->
                notify(
                        calledOff.inviter(),
                        TradeMessageKey.TRADE_CROSS_SERVER_CALLED_OFF,
                        Map.of("player", calledOff.target().name()));
            case CrossServerInvites.TimedOut timedOut ->
                notify(
                        timedOut.inviter(),
                        TradeMessageKey.TRADE_CROSS_SERVER_TIMEOUT,
                        Map.of("player", timedOut.targetName()));
        }
    }

    private void onAbort(TradeSignal signal) {
        CrossTradeHolder holder = sessions.get(signal.to().uuid());
        if (holder != null && holder.tradeId().equals(signal.tradeId())) {
            abort(holder, false);
        }
    }

    private boolean claim(CrossServerInvites.Incoming invite) {
        CrossTradeHolder holder =
                new CrossTradeHolder(invite.tradeId(), invite.target(), invite.inviter(), invite.inviterServer());
        return sessions.putIfAbsent(invite.target().uuid(), holder) == null;
    }

    private void openInviter(CrossServerInvites.Accepted accepted) {
        CrossTradeHolder holder = new CrossTradeHolder(
                accepted.tradeId(), accepted.inviter(), accepted.target(), accepted.targetServer());
        if (sessions.putIfAbsent(accepted.inviter().uuid(), holder) != null) {
            sendAbort(holder);
            notifyAcceptedBusy(accepted.inviter(), accepted.target());
            return;
        }
        scheduler.onEntity(
                accepted.inviter(),
                () -> {
                    if (!holder.escrowed()) {
                        window.open(holder);
                        invites.opened(accepted);
                    }
                },
                () -> abandon(holder));
    }

    private void openAccepted(CrossServerInvites.Incoming invite) {
        CrossTradeHolder holder = sessions.get(invite.target().uuid());
        if (holder == null || !holder.tradeId().equals(invite.tradeId())) {
            return;
        }
        scheduler.onEntity(
                invite.target(),
                () -> {
                    if (!holder.escrowed()) {
                        window.open(holder);
                    }
                },
                () -> abandon(holder));
    }

    private void releaseAbandoned(CrossServerInvites.Incoming invite) {
        CrossTradeHolder holder = sessions.get(invite.target().uuid());
        if (holder != null && holder.tradeId().equals(invite.tradeId()) && holder.beginEscrow()) {
            sessions.remove(invite.target().uuid(), holder);
            notify(invite.target(), TradeMessageKey.TRADE_CANCELLED, Map.of());
        }
    }

    private void abandon(CrossTradeHolder holder) {
        if (holder.beginEscrow()) {
            sessions.remove(holder.local().uuid(), holder);
            sendAbort(holder);
        }
    }

    private void sendAbort(CrossTradeHolder holder) {
        bus.send(new TradeSignal(
                holder.tradeId(), TradeSignalType.ABORT, holder.local(), holder.remote(), bus.localServer()));
    }

    private void notifyAcceptedBusy(PlayerRef inviter, PlayerRef target) {
        notify(inviter, TradeMessageKey.TRADE_CROSS_SERVER_ACCEPTED_BUSY, Map.of("player", target.name()));
    }

    private static CrossServerInvites.Incoming answered(CrossServerInvites.Answer answer) {
        return Objects.requireNonNull(answer.invite(), "a matched or expired answer carries its invite");
    }

    boolean acceptsItems(CrossTradeHolder holder) {
        return !holder.escrowed();
    }

    void confirm(CrossTradeHolder holder) {
        if (!holder.beginEscrow()) {
            return;
        }
        sessions.remove(holder.local().uuid(), holder);
        List<ItemStack> staked = window.live(holder.local())
                .map(inv -> {
                    List<ItemStack> read = TradeItemCodec.stacks(window.readOffer(inv));
                    window.clearOffer(inv);
                    return read;
                })
                .orElse(List.of());
        closeWindow(holder);
        notify(
                holder.local(),
                TradeMessageKey.TRADE_CROSS_SERVER_ESCROWED,
                Map.of("player", holder.remote().name()));
        String itemData = TradeItemBytes.encode(staked);
        int count = TradeItemBytes.totalCount(staked);
        scheduler.async(() -> coordinator.escrow(
                holder.tradeId(), holder.local(), holder.remoteServer(), holder.remote(), itemData, count, Map.of()));
    }

    void onWindowClosed(CrossTradeHolder holder, List<@Nullable ItemStack> contents) {
        if (!holder.beginEscrow()) {
            return;
        }
        sessions.remove(holder.local().uuid(), holder);
        deliver(holder.local(), TradeItemCodec.stacks(contents.toArray(new ItemStack[0])));
        notify(holder.local(), TradeMessageKey.TRADE_CANCELLED, Map.of());
        bus.send(new TradeSignal(
                holder.tradeId(), TradeSignalType.ABORT, holder.local(), holder.remote(), bus.localServer()));
    }

    private void abort(CrossTradeHolder holder, boolean tellPeer) {
        if (!holder.beginEscrow()) {
            return;
        }
        sessions.remove(holder.local().uuid(), holder);
        returnAndClose(holder);
        notify(holder.local(), TradeMessageKey.TRADE_CANCELLED, Map.of());
        if (tellPeer) {
            sendAbort(holder);
        }
    }

    public void flushAll() {
        for (CrossTradeHolder holder : List.copyOf(sessions.values())) {
            abort(holder, true);
        }
    }

    public void onQuit(Player quitter) {
        invites.forget(quitter.getUniqueId());
        CrossTradeHolder holder = sessions.get(quitter.getUniqueId());
        if (holder != null) {
            abort(holder, true);
        }
    }

    private void returnAndClose(CrossTradeHolder holder) {
        PlayerRef viewer = holder.local();
        scheduler.onEntity(viewer, () -> {
            boolean windowOpen = window.live(viewer).isPresent();
            List<ItemStack> staked = window.live(viewer)
                    .map(inv -> {
                        List<ItemStack> read = TradeItemCodec.stacks(window.readOffer(inv));
                        window.clearOffer(inv);
                        return read;
                    })
                    .orElse(List.of());
            deliverNow(viewer, staked);
            Player live = Bukkit.getPlayer(viewer.uuid());
            if (windowOpen && live != null && live.isOnline()) {
                live.closeInventory();
            }
        });
    }

    private void deliver(PlayerRef viewer, List<ItemStack> stacks) {
        scheduler.onEntity(viewer, () -> deliverNow(viewer, stacks));
    }

    private void deliverNow(PlayerRef viewer, List<ItemStack> stacks) {
        Player live = Bukkit.getPlayer(viewer.uuid());
        if (live == null || !live.isOnline() || stacks.isEmpty()) {
            return;
        }
        for (ItemStack stack : stacks) {
            live.getInventory()
                    .addItem(stack)
                    .values()
                    .forEach(extra -> live.getWorld().dropItemNaturally(live.getLocation(), extra));
        }
    }

    private void closeWindow(CrossTradeHolder holder) {
        PlayerRef viewer = holder.local();
        scheduler.onEntity(viewer, () -> {
            Player live = Bukkit.getPlayer(viewer.uuid());
            if (live != null && live.isOnline()) {
                live.closeInventory();
            }
        });
    }

    private void notifyExpired(PlayerRef who, CrossServerInvites.Incoming invite) {
        notify(
                who,
                TradeMessageKey.TRADE_REQUEST_EXPIRED,
                Map.of("player", invite.inviter().name()));
    }

    private void notify(PlayerRef who, TradeMessageKey key, Map<String, String> placeholders) {
        messageSink.deliver(who, messages.resolve(who, key, placeholders));
    }

    private static PlayerRef ref(Player player) {
        return new PlayerRef(player.getUniqueId(), player.getName());
    }

    private final class LivePresence implements TradePresence {

        @Override
        public Optional<PlayerRef> onlineByName(String name) {
            Player player = OnlineByName.player(players, name);
            return player != null && player.isOnline() ? Optional.of(ref(player)) : Optional.empty();
        }

        @Override
        public boolean isOnline(UUID player) {
            Player live = Bukkit.getPlayer(player);
            return live != null && live.isOnline();
        }

        @Override
        public boolean isTrading(UUID player) {
            return localSessions.isTrading(player) || sessions.containsKey(player);
        }
    }
}
