package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CurrencyPickerMenu {

    public static final String SPEC_ID = "currency-picker";

    private static final String SPEC_RESOURCE = "modules/economy/gui/currency-picker.conf";

    private final Menus menus;
    private final Messages messages;
    private final Scheduler scheduler;

    public CurrencyPickerMenu(Menus menus, Messages messages, Scheduler scheduler) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list(
                "economy:currency-picker", ctx -> ctx.subject(Selection.class).currencies());
        MenuText.text(
                bindings,
                "currency_picker_icon",
                ctx -> CurrencyIcons.materialFor(currencyOf(ctx), Material.SUNFLOWER)
                        .name());
        MenuText.markup(
                bindings,
                "currency_picker_name",
                ctx -> messages.resolve(
                        BukkitRefs.toRef(ctx.viewer()),
                        EconomyMessageKey.ECO_ADMIN_GUI_CURRENCY_NAME,
                        Map.of("currency", currencyOf(ctx).plural())));
        MenuText.markup(bindings, "currency_picker_lore", this::lore);
        MenuText.text(bindings, "currency_picker_active", ctx -> Boolean.toString(isActive(ctx)));
        bindings.action("economy:currency-pick", this::pickClicked);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(
            Player viewer, PlayerRef viewerRef, List<Currency> currencies, Currency active, Consumer<Currency> onPick) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(viewerRef, "viewerRef");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(active, "active");
        Objects.requireNonNull(onPick, "onPick");
        scheduler.onEntity(viewerRef, () -> menus.open(viewer, SPEC_ID, new Selection(currencies, active, onPick)));
    }

    private String lore(MenuContext ctx) {
        Currency currency = currencyOf(ctx);
        List<String> lines = new ArrayList<>();
        lines.add(messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                EconomyMessageKey.ECO_ADMIN_GUI_CURRENCY_LORE,
                Map.of("currency", currency.plural())));
        if (isActive(ctx)) {
            lines.add(messages.resolve(
                    BukkitRefs.toRef(ctx.viewer()), EconomyMessageKey.ECO_ADMIN_GUI_CURRENCY_ACTIVE_LORE, Map.of()));
        }
        return String.join("\n", lines);
    }

    private void pickClicked(MenuActionContext ctx) {
        ctx.subject(Selection.class).onPick().accept(ctx.entry(Currency.class));
    }

    private static boolean isActive(MenuContext ctx) {
        return currencyOf(ctx).equals(ctx.subject(Selection.class).active());
    }

    private static Currency currencyOf(MenuContext ctx) {
        return ctx.entry(Currency.class);
    }

    public record Selection(List<Currency> currencies, Currency active, Consumer<Currency> onPick) {

        public Selection {
            currencies = List.copyOf(Objects.requireNonNull(currencies, "currencies"));
            Objects.requireNonNull(active, "active");
            Objects.requireNonNull(onPick, "onPick");
        }
    }
}
