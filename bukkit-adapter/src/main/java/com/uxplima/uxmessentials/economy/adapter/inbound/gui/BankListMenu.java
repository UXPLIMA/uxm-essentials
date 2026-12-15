package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

import com.uxplima.uxmessentials.economy.application.BankService;
import com.uxplima.uxmessentials.economy.domain.BankError;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.SharedBank;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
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
public final class BankListMenu {

    public static final String SPEC_ID = "economy-banks";

    private static final String SPEC_RESOURCE = "modules/economy/gui/economy-banks.conf";

    private final Menus menus;
    private final BankService bankService;
    private final CurrencyRegistry currencies;
    private final TextInput textInput;
    private final CurrencyPickerMenu currencyPicker;
    private final Scheduler scheduler;
    private final Messages messages;
    private final Supplier<BankNavigation> navigation;

    public BankListMenu(
            Menus menus,
            BankService bankService,
            CurrencyRegistry currencies,
            TextInput textInput,
            CurrencyPickerMenu currencyPicker,
            Scheduler scheduler,
            Messages messages,
            Supplier<BankNavigation> navigation) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.bankService = Objects.requireNonNull(bankService, "bankService");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.currencyPicker = Objects.requireNonNull(currencyPicker, "currencyPicker");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.navigation = Objects.requireNonNull(navigation, "navigation");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("economy:banks", ctx -> subject(ctx).banks());
        bindings.condition(
                "economy:banks-empty", (ctx, args) -> subject(ctx).banks().isEmpty());
        MenuText.text(bindings, "bank_name", ctx -> entry(ctx).name());
        MenuText.text(bindings, "bank_id", ctx -> entry(ctx).id());
        MenuText.text(bindings, "bank_balance", ctx -> balanceText(entry(ctx)));
        MenuText.text(bindings, "bank_creator", ctx -> entry(ctx).creator().name());
        MenuText.text(
                bindings,
                "bank_members",
                ctx -> Integer.toString(entry(ctx).members().size()));
        bindings.action("economy:open-bank", this::openBank);
        bindings.action("economy:create-bank", this::createBank);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        PlayerRef viewer = new PlayerRef(player.getUniqueId(), player.getName());
        scheduler.async(() -> menus.open(player, SPEC_ID, snapshot(viewer)));
    }

    private BankGrid snapshot(PlayerRef viewer) {
        List<SharedBank> banks = new ArrayList<>();
        for (String id : bankService.getBankIdsForPlayer(viewer)) {
            bankService.getBank(id).ifPresent(banks::add);
        }
        return new BankGrid(banks);
    }

    private void openBank(MenuActionContext ctx) {
        SharedBank bank = ctx.entry(SharedBank.class);
        navigation.get().bankActionsView().open(ctx.player(), bank);
    }

    private void createBank(MenuActionContext ctx) {
        promptCreateName(ctx.player());
    }

    private BankGrid subject(MenuContext ctx) {
        return ctx.subject(BankGrid.class);
    }

    private SharedBank entry(MenuContext ctx) {
        return ctx.entry(SharedBank.class);
    }

    private static String balanceText(SharedBank bank) {
        return bank.balance().amount().toPlainString() + " "
                + bank.balance().currency().id().value();
    }

    private Component text(PlayerRef viewer, EconomyMessageKey key, Map<String, String> placeholders) {
        return StyledText.render(messages.resolve(viewer, key, placeholders)).decoration(TextDecoration.ITALIC, false);
    }

    private void promptCreateName(Player player) {
        PlayerRef viewer = new PlayerRef(player.getUniqueId(), player.getName());
        textInput.prompt(
                player,
                InputRequest.of("bank.create-name", EconomyMessageKey.BANK_CREATE_PROMPT_NAME.key()),
                name -> {
                    String cleanName = name.trim();
                    if (cleanName.isEmpty()) {
                        player.sendMessage(text(viewer, EconomyMessageKey.BANK_CREATE_NAME_EMPTY, Map.of()));
                        open(player);
                        return;
                    }
                    pickCurrency(player, viewer, cleanName);
                },
                () -> open(player));
    }

    private void pickCurrency(Player player, PlayerRef viewer, String cleanName) {
        currencyPicker.open(
                player,
                viewer,
                List.copyOf(currencies.all()),
                currencies.defaultCurrency(),
                currency -> submitCreate(player, viewer, cleanName, currency));
    }

    private void submitCreate(Player player, PlayerRef viewer, String cleanName, Currency currency) {
        scheduler.async(() -> {
            Result<SharedBank, BankError> res = bankService.createBank(cleanName, currency, viewer);
            scheduler.onEntity(viewer, () -> {
                if (res.isOk()) {
                    SharedBank bank = res.orElseThrow();
                    player.sendMessage(text(
                            viewer,
                            EconomyMessageKey.BANK_CREATE_SUCCESS,
                            Map.of("id", bank.id(), "name", bank.name())));
                } else {
                    player.sendMessage(text(viewer, res.errorOrThrow().messageKey(), Map.of()));
                }
                open(player);
            });
        });
    }

    public record BankGrid(List<SharedBank> banks) {

        public BankGrid {
            banks = List.copyOf(Objects.requireNonNull(banks, "banks"));
        }
    }
}
