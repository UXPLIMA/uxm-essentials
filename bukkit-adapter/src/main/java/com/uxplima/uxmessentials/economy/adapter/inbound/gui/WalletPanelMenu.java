package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.economy.application.EconomyNotifier;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.PlayerThread;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WalletPanelMenu {

    public static final String SPEC_ID = "economy-wallet";

    private static final String SPEC_RESOURCE = "modules/economy/gui/economy-wallet.conf";

    private final Menus menus;
    private final EconomyProvider economyProvider;
    private final Scheduler scheduler;
    private final EconomyNotifier notifier;
    private final TransactionsHistoryMenu historyView;
    private final NamespacedKey valueKey;
    private final NamespacedKey currencyKey;

    public WalletPanelMenu(
            Plugin plugin,
            Menus menus,
            EconomyProvider economyProvider,
            Scheduler scheduler,
            EconomyNotifier notifier,
            TransactionsHistoryMenu historyView) {
        Objects.requireNonNull(plugin, "plugin");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.economyProvider = Objects.requireNonNull(economyProvider, "economyProvider");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.historyView = Objects.requireNonNull(historyView, "historyView");
        this.valueKey = new NamespacedKey(plugin, "banknote_value");
        this.currencyKey = new NamespacedKey(plugin, "banknote_currency");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.text(
                bindings, "wallet_balance", ctx -> notifier.amount(subject(ctx).balance()));
        MenuText.text(
                bindings,
                "wallet_banknotes",
                ctx -> notifier.amount(subject(ctx).banknotes()));
        bindings.action("economy:open-history", this::openHistory);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 3, EngineLog.of(log)));
    }

    public void open(Player viewer, Currency currency) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(currency, "currency");
        PlayerRef viewerRef = new PlayerRef(viewer.getUniqueId(), viewer.getName());
        PlayerThread.run(
                scheduler,
                viewerRef,
                () -> {
                    Money banknotes = Money.of(currency, calculateBanknotesValue(viewer, currency));
                    scheduler.async(() -> {
                        Money balance = economyProvider.balance(viewerRef, currency);
                        menus.open(viewer, SPEC_ID, new WalletSubject(currency, balance, banknotes));
                    });
                },
                () -> {});
    }

    private void openHistory(MenuActionContext ctx) {
        Player player = ctx.player();
        historyView.open(ctx.viewer(), player.getUniqueId(), player.getName());
    }

    private WalletSubject subject(MenuContext ctx) {
        return ctx.subject(WalletSubject.class);
    }

    private BigDecimal calculateBanknotesValue(Player player, Currency currency) {
        BigDecimal total = BigDecimal.ZERO;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType() != Material.PAPER) {
                continue;
            }
            total = total.add(banknoteValue(item, currency));
        }
        return total;
    }

    private BigDecimal banknoteValue(ItemStack item, Currency currency) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return BigDecimal.ZERO;
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String valStr = pdc.get(valueKey, PersistentDataType.STRING);
        String currStr = pdc.get(currencyKey, PersistentDataType.STRING);
        if (valStr == null
                || currStr == null
                || !currStr.equalsIgnoreCase(currency.id().value())) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(valStr).multiply(BigDecimal.valueOf(item.getAmount()));
        } catch (NumberFormatException malformed) {
            return BigDecimal.ZERO;
        }
    }

    public record WalletSubject(Currency currency, Money balance, Money banknotes) {

        public WalletSubject {
            Objects.requireNonNull(currency, "currency");
            Objects.requireNonNull(balance, "balance");
            Objects.requireNonNull(banknotes, "banknotes");
        }
    }
}
