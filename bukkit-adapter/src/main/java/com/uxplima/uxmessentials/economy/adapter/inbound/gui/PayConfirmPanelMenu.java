package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.economy.application.Pay;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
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
public final class PayConfirmPanelMenu {

    public static final String SPEC_ID = "economy-pay-confirm";

    private static final String SPEC_RESOURCE = "modules/economy/gui/economy-pay-confirm.conf";

    private final Menus menus;
    private final Pay pay;
    private final Scheduler scheduler;

    public PayConfirmPanelMenu(Menus menus, Pay pay, Scheduler scheduler) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.pay = Objects.requireNonNull(pay, "pay");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.text(
                bindings, "payconfirm_target", ctx -> subject(ctx).target().name());
        MenuText.text(
                bindings, "payconfirm_amount", ctx -> amountText(subject(ctx).amount()));
        bindings.action("economy:pay-confirm", this::confirm);
        bindings.action("economy:pay-cancel", ctx -> ctx.player().closeInventory());
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 1, EngineLog.of(log)));
    }

    public void open(Player viewer, PlayerRef target, Money amount) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(amount, "amount");
        menus.open(viewer, SPEC_ID, new PendingPayment(target, amount));
    }

    private void confirm(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        Player player = ctx.player();
        scheduler.async(() -> {
            pay.confirm(viewer);
            scheduler.onEntity(viewer, player::closeInventory);
        });
    }

    private PendingPayment subject(MenuContext ctx) {
        return ctx.subject(PendingPayment.class);
    }

    private static String amountText(Money amount) {
        return amount.amount().toPlainString() + " " + amount.currency().id().value();
    }

    public record PendingPayment(PlayerRef target, Money amount) {

        public PendingPayment {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(amount, "amount");
        }
    }
}
