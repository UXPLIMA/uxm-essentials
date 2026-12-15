package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.economy.application.port.HistoryRecord;
import com.uxplima.uxmessentials.economy.application.port.TransactionHistory;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class TransactionsHistoryMenu {

    public static final String SPEC_ID = "economy-transactions";

    private static final String SPEC_RESOURCE = "modules/economy/gui/economy-transactions.conf";

    private static final int PAGE_LIMIT = 200;

    private final Menus menus;
    private final TransactionHistory history;
    private final Scheduler scheduler;
    private final DateTimeFormatter formatter;

    public TransactionsHistoryMenu(Menus menus, TransactionHistory history, Scheduler scheduler, ZoneId timeZone) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.history = Objects.requireNonNull(history, "history");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.formatter =
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(Objects.requireNonNull(timeZone, "timeZone"));
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("economy:transactions", ctx -> subject(ctx).records());
        MenuText.text(bindings, "history_title_key", ctx -> subject(ctx).titleKey());
        MenuText.text(bindings, "history_player", ctx -> subject(ctx).titleArg());
        MenuText.text(bindings, "history_bank", ctx -> subject(ctx).titleArg());
        MenuText.text(bindings, "history_icon", ctx -> iconMaterial(entry(ctx)));
        MenuText.text(bindings, "history_type_key", ctx -> typeKey(entry(ctx)));
        MenuText.text(bindings, "history_id", ctx -> Long.toString(entry(ctx).id()));
        MenuText.text(
                bindings, "history_date", ctx -> formatter.format(entry(ctx).timestamp()));
        MenuText.text(bindings, "history_from", ctx -> sender(entry(ctx)));
        MenuText.text(bindings, "history_to", ctx -> receiver(entry(ctx)));
        MenuText.text(bindings, "history_amount", ctx -> amountText(entry(ctx)));
        MenuText.text(bindings, "history_reason", ctx -> entry(ctx).reason());
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer, @Nullable UUID targetPlayer, String targetName) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(targetName, "targetName");
        scheduler.async(() -> {
            history.flush();
            HistoryView snapshot = targetPlayer == null
                    ? new HistoryView(
                            List.copyOf(history.queryGlobalTransactions(PAGE_LIMIT, 0)),
                            EconomyMessageKey.HISTORY_GUI_TITLE_GLOBAL.key(),
                            "")
                    : new HistoryView(
                            List.copyOf(history.queryTransactions(targetPlayer, PAGE_LIMIT, 0)),
                            EconomyMessageKey.HISTORY_GUI_TITLE_PLAYER.key(),
                            targetName);
            menus.open(viewer, SPEC_ID, snapshot);
        });
    }

    public void openForBank(Player viewer, String bankId, String bankName) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(bankId, "bankId");
        Objects.requireNonNull(bankName, "bankName");
        scheduler.async(() -> {
            history.flush();
            HistoryView snapshot = new HistoryView(
                    List.copyOf(history.queryBankTransactions(bankId, PAGE_LIMIT, 0)),
                    EconomyMessageKey.HISTORY_GUI_TITLE_BANK.key(),
                    bankName);
            menus.open(viewer, SPEC_ID, snapshot);
        });
    }

    private HistoryView subject(MenuContext ctx) {
        return ctx.subject(HistoryView.class);
    }

    private HistoryRecord entry(MenuContext ctx) {
        return ctx.entry(HistoryRecord.class);
    }

    private static String iconMaterial(HistoryRecord record) {
        if (record.reason().startsWith("ADMIN_")) {
            return "GOLD_BLOCK";
        }
        if ("CREDIT".equalsIgnoreCase(record.type())) {
            return "GREEN_WOOL";
        }
        if ("DEBIT".equalsIgnoreCase(record.type())) {
            return "RED_WOOL";
        }
        return "PAPER";
    }

    private static String typeKey(HistoryRecord record) {
        if (record.reason().startsWith("ADMIN_")) {
            return EconomyMessageKey.HISTORY_GUI_TYPE_ADMIN.key();
        }
        if ("CREDIT".equalsIgnoreCase(record.type())) {
            return EconomyMessageKey.HISTORY_GUI_TYPE_CREDIT.key();
        }
        if ("DEBIT".equalsIgnoreCase(record.type())) {
            return EconomyMessageKey.HISTORY_GUI_TYPE_DEBIT.key();
        }
        return EconomyMessageKey.HISTORY_GUI_TYPE_TRANSFER.key();
    }

    private static String sender(HistoryRecord record) {
        if (record.fromName() != null) {
            return record.fromName();
        }
        return record.fromUuid() != null ? record.fromUuid() : "-";
    }

    private static String receiver(HistoryRecord record) {
        if (record.toName() != null) {
            return record.toName();
        }
        return record.toUuid() != null ? record.toUuid() : "-";
    }

    private static String amountText(HistoryRecord record) {
        return record.amount().toPlainString() + " " + record.currency();
    }

    public record HistoryView(List<HistoryRecord> records, String titleKey, String titleArg) {

        public HistoryView {
            records = List.copyOf(Objects.requireNonNull(records, "records"));
            Objects.requireNonNull(titleKey, "titleKey");
            Objects.requireNonNull(titleArg, "titleArg");
        }
    }
}
