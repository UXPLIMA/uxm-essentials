package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.economy.application.EconomyNotifier;
import com.uxplima.uxmessentials.economy.domain.AmountParseError;
import com.uxplima.uxmessentials.economy.domain.AmountParser;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EconomyBulkMenu {

    public static final String SPEC_ID = "economy-bulk";

    private static final String SPEC_RESOURCE = "modules/economy/gui/economy-bulk.conf";
    private static final int ROWS = 3;

    private final Menus menus;
    private final GuiText guiText;
    private final Scheduler scheduler;
    private final TextInput textInput;
    private final EcoAdminOps ops;
    private final CurrencyRegistry currencies;
    private final EconomyNotifier notifier;
    private final CurrencyPickerMenu currencyPicker;
    private final BiConsumer<Player, PlayerRef> onBack;

    public EconomyBulkMenu(
            Menus menus,
            GuiText guiText,
            Scheduler scheduler,
            TextInput textInput,
            EcoAdminOps ops,
            CurrencyRegistry currencies,
            EconomyNotifier notifier,
            CurrencyPickerMenu currencyPicker,
            BiConsumer<Player, PlayerRef> onBack) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.ops = Objects.requireNonNull(ops, "ops");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.currencyPicker = Objects.requireNonNull(currencyPicker, "currencyPicker");
        this.onBack = Objects.requireNonNull(onBack, "onBack");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.action("economy:bulk-giveall", this::promptGiveAll);
        bindings.action("economy:bulk-resetall", this::confirmResetAll);
        bindings.action("economy:bulk-select-currency", this::openCurrencyPicker);
        bindings.action("economy:bulk-back", ctx -> onBack.accept(ctx.player(), BukkitRefs.toRef(ctx.viewer())));
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
    }

    public void open(Player viewer, PlayerRef viewerRef) {
        open(viewer, viewerRef, currencies.defaultCurrency());
    }

    public void open(Player viewer, PlayerRef viewerRef, Currency active) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(viewerRef, "viewerRef");
        Objects.requireNonNull(active, "active");
        menus.open(viewer, SPEC_ID, new BulkSubject(active));
    }

    private void promptGiveAll(MenuActionContext ctx) {
        Player viewer = ctx.player();
        PlayerRef viewerRef = BukkitRefs.toRef(ctx.viewer());
        Currency active = ctx.subject(BulkSubject.class).active();
        textInput.prompt(
                viewer,
                InputRequest.of("eco.bulk-amount", EconomyMessageKey.ECO_ADMIN_GUI_AMOUNT_PROMPT.key()),
                text -> applyGiveAll(viewer, viewerRef, active, text),
                () -> open(viewer, viewerRef, active));
    }

    void applyGiveAll(Player viewer, PlayerRef viewerRef, Currency active, String raw) {
        Result<Money, AmountParseError> parsed = AmountParser.parse(raw, active);
        if (parsed.isErr()) {
            notifier.send(viewerRef, parsed.errorOrThrow().messageKey());
            open(viewer, viewerRef, active);
            return;
        }
        Money money = parsed.orElseThrow();
        scheduler.async(() -> ops.giveAll(viewerRef, money));
        open(viewer, viewerRef, active);
    }

    private void confirmResetAll(MenuActionContext ctx) {
        Player viewer = ctx.player();
        PlayerRef viewerRef = BukkitRefs.toRef(ctx.viewer());
        Currency active = ctx.subject(BulkSubject.class).active();
        Component title = guiText.text(viewerRef, EconomyMessageKey.ECO_ADMIN_GUI_RESETALL_CONFIRM_TITLE);
        menus.confirm(
                ctx.viewer(), title, () -> resetAll(viewer, viewerRef, active), () -> open(viewer, viewerRef, active));
    }

    void resetAll(Player viewer, PlayerRef viewerRef, Currency active) {
        scheduler.async(() -> ops.resetAll(viewerRef, active));
        open(viewer, viewerRef, active);
    }

    private void openCurrencyPicker(MenuActionContext ctx) {
        Player viewer = ctx.player();
        PlayerRef viewerRef = BukkitRefs.toRef(ctx.viewer());
        Currency active = ctx.subject(BulkSubject.class).active();
        List<Currency> all = List.copyOf(currencies.all());
        currencyPicker.open(viewer, viewerRef, all, active, chosen -> open(viewer, viewerRef, chosen));
    }

    public record BulkSubject(Currency active) implements EcoCurrencySubject {

        public BulkSubject {
            Objects.requireNonNull(active, "active");
        }
    }
}
