package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.economy.application.EconomyNotifier;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.AmountParseError;
import com.uxplima.uxmessentials.economy.domain.AmountParser;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EconomyTargetMenu {

    public static final String SPEC_ID = "economy-target";

    private static final String SPEC_RESOURCE = "modules/economy/gui/economy-target.conf";
    private static final int ROWS = 5;

    private final Menus menus;
    private final GuiText guiText;
    private final Messages messages;
    private final Scheduler scheduler;
    private final TextInput textInput;
    private final EconomyProvider economy;
    private final EcoAdminOps ops;
    private final CurrencyRegistry currencies;
    private final EconomyNotifier notifier;
    private final TransactionsHistoryMenu historyView;
    private final CurrencyPickerMenu currencyPicker;
    private final BiConsumer<Player, PlayerRef> onBack;

    public EconomyTargetMenu(
            Menus menus,
            GuiText guiText,
            Messages messages,
            Scheduler scheduler,
            TextInput textInput,
            EconomyProvider economy,
            EcoAdminOps ops,
            CurrencyRegistry currencies,
            EconomyNotifier notifier,
            TransactionsHistoryMenu historyView,
            CurrencyPickerMenu currencyPicker,
            BiConsumer<Player, PlayerRef> onBack) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.ops = Objects.requireNonNull(ops, "ops");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.historyView = Objects.requireNonNull(historyView, "historyView");
        this.currencyPicker = Objects.requireNonNull(currencyPicker, "currencyPicker");
        this.onBack = Objects.requireNonNull(onBack, "onBack");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.text(bindings, "eco_target", ctx -> subject(ctx).target().name());
        MenuText.text(
                bindings,
                "eco_currency",
                ctx -> ctx.subject(EcoCurrencySubject.class).active().plural());
        MenuText.markup(bindings, "eco_target_balances", this::balancesLore);
        bindings.condition(
                "economy:multi-currency", (ctx, args) -> currencies.all().size() > 1);
        bindings.action("economy:target-give", ctx -> prompt(ctx, EcoAdminOps.Verb.GIVE));
        bindings.action("economy:target-take", ctx -> prompt(ctx, EcoAdminOps.Verb.TAKE));
        bindings.action("economy:target-set", ctx -> prompt(ctx, EcoAdminOps.Verb.SET));
        bindings.action("economy:target-reset", this::confirmReset);
        bindings.action("economy:target-history", this::openHistory);
        bindings.action("economy:target-select-currency", this::openCurrencyPicker);
        bindings.action("economy:target-back", ctx -> onBack.accept(ctx.player(), BukkitRefs.toRef(ctx.viewer())));
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
    }

    public void open(Player viewer, PlayerRef viewerRef, PlayerRef target) {
        open(viewer, viewerRef, target, currencies.defaultCurrency());
    }

    public void open(Player viewer, PlayerRef viewerRef, PlayerRef target, Currency active) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(viewerRef, "viewerRef");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(active, "active");
        scheduler.async(() -> {
            List<Money> balances = readBalances(target);
            menus.open(viewer, SPEC_ID, new TargetSubject(target, active, List.copyOf(balances)));
        });
    }

    private List<Money> readBalances(PlayerRef target) {
        List<Money> balances = new ArrayList<>();
        for (Currency currency : currencies.all()) {
            balances.add(economy.balance(target, currency));
        }
        return balances;
    }

    private String balancesLore(MenuContext ctx) {
        return subject(ctx).balances().stream()
                .map(balance -> messages.resolve(
                        BukkitRefs.toRef(ctx.viewer()),
                        EconomyMessageKey.ECO_ADMIN_GUI_TARGET_HEAD_LORE,
                        Map.of("eco_currency", balance.currency().plural(), "eco_amount", notifier.amount(balance))))
                .collect(Collectors.joining("\n"));
    }

    private void prompt(MenuActionContext ctx, EcoAdminOps.Verb verb) {
        Player viewer = ctx.player();
        PlayerRef viewerRef = BukkitRefs.toRef(ctx.viewer());
        TargetSubject subject = ctx.subject(TargetSubject.class);
        textInput.prompt(
                viewer,
                InputRequest.of("eco.amount", EconomyMessageKey.ECO_ADMIN_GUI_AMOUNT_PROMPT.key()),
                text -> applyAmount(viewer, viewerRef, subject.target(), subject.active(), verb, text),
                () -> open(viewer, viewerRef, subject.target(), subject.active()));
    }

    void applyAmount(
            Player viewer, PlayerRef viewerRef, PlayerRef target, Currency active, EcoAdminOps.Verb verb, String raw) {
        Result<Money, AmountParseError> parsed = AmountParser.parse(raw, active);
        if (parsed.isErr()) {
            notifier.send(viewerRef, parsed.errorOrThrow().messageKey());
            open(viewer, viewerRef, target, active);
            return;
        }
        Money money = parsed.orElseThrow();
        scheduler.async(() -> ops.dispatch(verb, viewerRef, target, money));
        open(viewer, viewerRef, target, active);
    }

    private void confirmReset(MenuActionContext ctx) {
        Player viewer = ctx.player();
        PlayerRef viewerRef = BukkitRefs.toRef(ctx.viewer());
        TargetSubject subject = ctx.subject(TargetSubject.class);
        PlayerRef target = subject.target();
        Currency active = subject.active();
        Component title = guiText.text(
                viewerRef, EconomyMessageKey.ECO_ADMIN_GUI_RESET_CONFIRM_TITLE, Map.of("eco_target", target.name()));
        menus.confirm(
                ctx.viewer(),
                title,
                () -> {
                    scheduler.async(() -> ops.reset(viewerRef, target, active));
                    open(viewer, viewerRef, target, active);
                },
                () -> open(viewer, viewerRef, target, active));
    }

    private void openHistory(MenuActionContext ctx) {
        TargetSubject subject = ctx.subject(TargetSubject.class);
        PlayerRef target = subject.target();
        historyView.open(ctx.viewer(), target.uuid(), target.name());
    }

    private void openCurrencyPicker(MenuActionContext ctx) {
        Player viewer = ctx.player();
        PlayerRef viewerRef = BukkitRefs.toRef(ctx.viewer());
        TargetSubject subject = ctx.subject(TargetSubject.class);
        PlayerRef target = subject.target();
        List<Currency> all = List.copyOf(currencies.all());
        currencyPicker.open(
                viewer, viewerRef, all, subject.active(), chosen -> open(viewer, viewerRef, target, chosen));
    }

    private TargetSubject subject(MenuContext ctx) {
        return ctx.subject(TargetSubject.class);
    }

    public record TargetSubject(PlayerRef target, Currency active, List<Money> balances) implements EcoCurrencySubject {

        public TargetSubject {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(active, "active");
            balances = List.copyOf(balances);
        }
    }
}
