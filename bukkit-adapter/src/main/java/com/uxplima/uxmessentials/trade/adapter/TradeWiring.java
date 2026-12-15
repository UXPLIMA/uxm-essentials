package com.uxplima.uxmessentials.trade.adapter;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.trade.TradeRepositories;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.log.AuditChannel;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.HiddenPlayers;
import com.uxplima.uxmessentials.shared.application.port.RequestIgnores;
import com.uxplima.uxmessentials.trade.adapter.inbound.command.TradeCommand;
import com.uxplima.uxmessentials.trade.adapter.inbound.gui.CrossServerTradeView;
import com.uxplima.uxmessentials.trade.adapter.inbound.gui.CrossTradeWindow;
import com.uxplima.uxmessentials.trade.adapter.inbound.gui.TradeExperiencePrompt;
import com.uxplima.uxmessentials.trade.adapter.inbound.gui.TradeMoneyPrompt;
import com.uxplima.uxmessentials.trade.adapter.inbound.gui.TradeSessions;
import com.uxplima.uxmessentials.trade.adapter.inbound.gui.TradeView;
import com.uxplima.uxmessentials.trade.adapter.inbound.gui.TradeWindow;
import com.uxplima.uxmessentials.trade.adapter.inbound.listener.TradeReconcileListener;
import com.uxplima.uxmessentials.trade.adapter.inbound.listener.TradeReturnListener;
import com.uxplima.uxmessentials.trade.adapter.outbound.BukkitTradeExperience;
import com.uxplima.uxmessentials.trade.adapter.outbound.BukkitTradeItemDelivery;
import com.uxplima.uxmessentials.trade.adapter.outbound.BukkitTradeItemReceiver;
import com.uxplima.uxmessentials.trade.adapter.outbound.BusTradeBus;
import com.uxplima.uxmessentials.trade.adapter.outbound.LoggingTradeAudit;
import com.uxplima.uxmessentials.trade.application.CrossServerInvites;
import com.uxplima.uxmessentials.trade.application.CrossServerTrade;
import com.uxplima.uxmessentials.trade.application.ReturnTradeItems;
import com.uxplima.uxmessentials.trade.application.TradeConfig;
import com.uxplima.uxmessentials.trade.application.TradeCooldown;
import com.uxplima.uxmessentials.trade.application.TradeRequests;
import com.uxplima.uxmessentials.trade.application.TradeSettlement;
import com.uxplima.uxmessentials.trade.application.TradeSignal;
import com.uxplima.uxmessentials.trade.application.port.TradeAudit;
import com.uxplima.uxmessentials.trade.application.port.TradeEconomy;
import com.uxplima.uxmessentials.trade.application.port.TradeEscrowStore;
import com.uxplima.uxmessentials.trade.application.port.TradeExperience;
import com.uxplima.uxmessentials.trade.application.port.TradeItemDelivery;
import com.uxplima.uxmessentials.trade.domain.TradeMessageKey;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class TradeWiring {

    private TradeWiring() {}

    public static Wired wire(
            ModuleContext ctx,
            AuditChannel auditChannel,
            TextInput textInput,
            @Nullable TradeEconomy economy,
            Persistence persistence,
            Bus bus,
            Menus menus,
            MenuBindings menuBindings,
            Path dataFolder,
            Supplier<Set<String>> livePeers,
            BooleanSupplier running,
            RequestIgnores ignores,
            HiddenPlayers hidden) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(ignores, "ignores");
        Objects.requireNonNull(hidden, "hidden");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(running, "running");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        TradeConfig config = TradeConfig.from(ctx.config());
        KernelPorts kernel = ctx.kernel();
        TradeSessions sessions = new TradeSessions();
        TradeExperience experience = new BukkitTradeExperience(Bukkit.getServer(), kernel.scheduler(), kernel.log());
        boolean moneyEnabled = economy != null;
        TradeSettlement settlement = new TradeSettlement(economy != null ? economy : itemsOnlyEconomy(), experience);
        TradeMoneyPrompt moneyPrompt = (player, viewer, currencyId, onSubmit, onCancel) -> textInput.prompt(
                player,
                InputRequest.of(
                        "trade.money", TradeMessageKey.TRADE_MONEY_PROMPT.key(), Map.of("currency", currencyId)),
                onSubmit,
                onCancel);
        TradeExperiencePrompt experiencePrompt = (player, viewer, onSubmit, onCancel) -> textInput.prompt(
                player,
                InputRequest.of("trade.experience", TradeMessageKey.TRADE_EXPERIENCE_PROMPT.key()),
                onSubmit,
                onCancel);
        TradeAudit audit = new LoggingTradeAudit(auditChannel.logger());
        TradeWindow window = new TradeWindow(
                kernel.messages(),
                menus,
                moneyEnabled ? config.currenciesAllowed() : List.of(),
                dataFolder,
                kernel.log());
        ReturnTradeItems returns = new ReturnTradeItems(
                kernel.scheduler(),
                TradeRepositories.itemReturns(persistence, Clock.systemUTC(), kernel.log()),
                new BukkitTradeItemReceiver(),
                new Notifier(kernel.messages(), kernel.messageSink()),
                kernel.log(),
                running);
        TradeView view = new TradeView(
                kernel.messages(),
                kernel.messageSink(),
                kernel.scheduler(),
                config,
                sessions,
                window,
                moneyPrompt,
                experiencePrompt,
                settlement,
                experience,
                audit,
                kernel.events(),
                returns);
        view.register(menuBindings);
        Clock clock = Clock.systemUTC();
        TradeRequests requests = new TradeRequests(clock, Duration.ofSeconds(config.requestExpirySeconds()));
        TradeCooldown cooldown = new TradeCooldown(clock, Duration.ofSeconds(config.cooldownSeconds()));
        List<Listener> listeners = new java.util.ArrayList<>();
        listeners.add(view.newListener());
        listeners.add(new TradeReturnListener(returns, kernel.scheduler()));
        @Nullable CrossServerTradeView crossView = null;
        if (config.crossServer()) {
            crossView = buildCrossServer(
                    ctx,
                    config,
                    economy,
                    persistence,
                    bus,
                    clock,
                    listeners,
                    menus,
                    menuBindings,
                    dataFolder,
                    new CrossInviteSeams(sessions, cooldown, livePeers));
        }
        TradeCommand command = new TradeCommand(
                requests,
                cooldown,
                config,
                sessions,
                view::open,
                kernel.messages(),
                crossView,
                kernel.playerLookup(),
                ignores,
                hidden);
        return new Wired(List.of(command), List.copyOf(listeners), config, sessions, view, crossView, command::request);
    }

    private static CrossServerTradeView buildCrossServer(
            ModuleContext ctx,
            TradeConfig config,
            @Nullable TradeEconomy economy,
            Persistence persistence,
            Bus bus,
            Clock clock,
            List<Listener> listeners,
            Menus menus,
            MenuBindings menuBindings,
            Path dataFolder,
            CrossInviteSeams seams) {
        KernelPorts kernel = ctx.kernel();
        TradeEscrowStore escrows = TradeRepositories.escrowStore(persistence);
        TradeItemDelivery delivery = new BukkitTradeItemDelivery(kernel.scheduler());
        BusTradeBus tradeBus = new BusTradeBus(bus.publisher(), config.crossServer(), kernel.log());
        TradeEconomy escrowEconomy = economy != null ? economy : itemsOnlyEconomy();
        CrossServerTrade coordinator =
                new CrossServerTrade(escrows, escrowEconomy, tradeBus, delivery, clock, kernel.log());
        CrossServerTradeView crossView = new CrossServerTradeView(
                kernel.messages(),
                kernel.messageSink(),
                kernel.scheduler(),
                coordinator,
                tradeBus,
                new CrossTradeWindow(kernel.messages(), menus, dataFolder, kernel.log()),
                seams.sessions(),
                kernel.playerLookup(),
                presence -> new CrossServerInvites(
                        tradeBus,
                        presence,
                        seams.livePeers(),
                        seams.cooldown(),
                        clock,
                        Duration.ofSeconds(config.requestExpirySeconds())));
        crossView.register(menuBindings);
        java.util.function.Consumer<TradeSignal> route = signal -> {
            coordinator.onSignal(signal);
            crossViewOnSignal(crossView, signal);
        };
        tradeBus.subscribe(route);
        bus.registry().register(tradeBus::onFrame);
        listeners.add(crossView.newListener());
        listeners.add(new TradeReconcileListener(kernel.scheduler(), coordinator));
        return crossView;
    }

    private static void crossViewOnSignal(CrossServerTradeView crossView, TradeSignal signal) {
        crossView.onSignal(signal);
    }

    private record CrossInviteSeams(TradeSessions sessions, TradeCooldown cooldown, Supplier<Set<String>> livePeers) {}

    private static TradeEconomy itemsOnlyEconomy() {
        return new TradeEconomy() {
            @Override
            public boolean canAfford(
                    com.uxplima.uxmessentials.shared.domain.PlayerRef who,
                    java.math.BigDecimal amount,
                    String currencyId) {
                return true;
            }

            @Override
            public boolean transfer(
                    com.uxplima.uxmessentials.shared.domain.PlayerRef from,
                    com.uxplima.uxmessentials.shared.domain.PlayerRef to,
                    java.math.BigDecimal amount,
                    String currencyId) {
                return true;
            }

            @Override
            public boolean withdraw(
                    com.uxplima.uxmessentials.shared.domain.PlayerRef who,
                    java.math.BigDecimal amount,
                    String currencyId) {
                return true;
            }

            @Override
            public void deposit(
                    com.uxplima.uxmessentials.shared.domain.PlayerRef who,
                    java.math.BigDecimal amount,
                    String currencyId) {}
        };
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            TradeConfig config,
            TradeSessions sessions,
            TradeView view,
            @Nullable CrossServerTradeView crossView,
            BiConsumer<Player, String> request) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(config, "config");
            Objects.requireNonNull(sessions, "sessions");
            Objects.requireNonNull(view, "view");
            Objects.requireNonNull(request, "request");
        }

        public void open(Player a, Player b) {
            view.open(a, b);
        }

        public void closeAll() {
            view.closeAll();
            if (crossView != null) {
                crossView.flushAll();
            }
        }
    }
}
