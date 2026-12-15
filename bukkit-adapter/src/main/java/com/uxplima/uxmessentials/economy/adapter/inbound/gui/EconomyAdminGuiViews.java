package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.EcoAdmin;
import com.uxplima.uxmessentials.economy.application.EconomyNotifier;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.PlayerPickerView;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EconomyAdminGuiViews {

    private final EconomyAdminMenu hub;

    private EconomyAdminGuiViews(EconomyAdminMenu hub) {
        this.hub = Objects.requireNonNull(hub, "hub");
    }

    public EconomyAdminMenu hub() {
        return hub;
    }

    public static EconomyAdminGuiViews create(
            Menus menus,
            MenuBindings menuBindings,
            Path dataFolder,
            Logger log,
            GuiText guiText,
            Messages messages,
            Scheduler scheduler,
            PlayerPickerView picker,
            CurrencyPickerMenu currencyPicker,
            com.uxplima.uxmlib.gui.input.TextInput textInput,
            PlayerLookup players,
            EconomyProvider economy,
            EcoAdmin ecoAdmin,
            CurrencyRegistry currencies,
            EconomyNotifier notifier,
            TransactionsHistoryMenu historyView) {
        EcoAdminOps ops = new EcoAdminOps(ecoAdmin);
        EconomyAdminMenu[] hubHolder = new EconomyAdminMenu[1];
        EconomyTargetMenu targetMenu = new EconomyTargetMenu(
                menus,
                guiText,
                messages,
                scheduler,
                textInput,
                economy,
                ops,
                currencies,
                notifier,
                historyView,
                currencyPicker,
                (player, viewer) -> hubHolder[0].open(player, viewer));
        targetMenu.register(menuBindings, dataFolder, log);
        EconomyBulkMenu bulkMenu = new EconomyBulkMenu(
                menus,
                guiText,
                scheduler,
                textInput,
                ops,
                currencies,
                notifier,
                currencyPicker,
                (player, viewer) -> hubHolder[0].open(player, viewer));
        bulkMenu.register(menuBindings, dataFolder, log);
        EconomyAdminMenu hub =
                new EconomyAdminMenu(menus, scheduler, picker, players, targetMenu, bulkMenu, historyView);
        hub.register(menuBindings, dataFolder, log);
        hubHolder[0] = hub;
        return new EconomyAdminGuiViews(hub);
    }
}
