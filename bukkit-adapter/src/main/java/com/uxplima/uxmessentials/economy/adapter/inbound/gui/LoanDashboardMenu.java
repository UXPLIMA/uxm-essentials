package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.economy.application.EconomyNotifier;
import com.uxplima.uxmessentials.economy.application.LoanService;
import com.uxplima.uxmessentials.economy.domain.AmountParseError;
import com.uxplima.uxmessentials.economy.domain.AmountParser;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Loan;
import com.uxplima.uxmessentials.economy.domain.LoanError;
import com.uxplima.uxmessentials.economy.domain.Money;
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
import com.uxplima.uxmlib.menu.spec.ClickKind;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LoanDashboardMenu {

    public static final String SPEC_ID = "economy-loan";

    private static final String SPEC_RESOURCE = "modules/economy/gui/economy-loan.conf";
    private static final int ROWS = 3;

    private final Menus menus;
    private final LoanService loanService;
    private final CurrencyRegistry currencies;
    private final TextInput textInput;
    private final Scheduler scheduler;
    private final Messages messages;
    private final EconomyNotifier notifier;
    private final LoanRequestFlow requestFlow;

    public LoanDashboardMenu(
            Menus menus,
            LoanService loanService,
            CurrencyRegistry currencies,
            TextInput textInput,
            Scheduler scheduler,
            Messages messages,
            EconomyNotifier notifier,
            CurrencyPickerMenu picker) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.loanService = Objects.requireNonNull(loanService, "loanService");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        Objects.requireNonNull(picker, "picker");
        this.requestFlow =
                new LoanRequestFlow(loanService, currencies, textInput, scheduler, notifier, picker, this::open);
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.markup(bindings, "loan_profile_name", ctx -> resolve(ctx, EconomyMessageKey.LOAN_GUI_PROFILE_NAME));
        MenuText.markup(bindings, "loan_profile_lore", this::profileLore);
        MenuText.text(bindings, "loan_entry_icon", ctx -> "BOOK");
        MenuText.markup(bindings, "loan_entry_name", this::entryName);
        MenuText.markup(bindings, "loan_entry_lore", this::entryLore);
        MenuText.text(bindings, "loan_custom_icon", ctx -> subject(ctx).customNext() ? "GOLD_BLOCK" : "GOLD_NUGGET");
        MenuText.markup(
                bindings,
                "loan_custom_name",
                ctx -> resolve(
                        ctx,
                        subject(ctx).customNext()
                                ? EconomyMessageKey.LOAN_GUI_CUSTOM_ARMED_NAME
                                : EconomyMessageKey.LOAN_GUI_CUSTOM_NAME));
        MenuText.markup(
                bindings,
                "loan_custom_lore",
                ctx -> resolve(
                        ctx,
                        subject(ctx).customNext()
                                ? EconomyMessageKey.LOAN_GUI_CUSTOM_ARMED_LORE
                                : EconomyMessageKey.LOAN_GUI_CUSTOM_LORE));
        bindings.list("economy:loan-list", ctx -> subject(ctx).loans());
        bindings.action("economy:loan-entry", this::onEntryClick);
        bindings.action("economy:loan-custom", this::toggleCustom);
        bindings.action("economy:loan-request", ctx -> requestFlow.start(ctx.player()));
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        PlayerRef viewerRef = new PlayerRef(player.getUniqueId(), player.getName());
        scheduler.async(() -> {
            Loan.CreditScore creditScore = loanService.getCreditScore(viewerRef);
            LoanService.LoanQuote quote = loanService.quote(creditScore.score());
            List<Loan> activeLoans = loanService.getActiveLoans(viewerRef);
            menus.open(player, SPEC_ID, new LoanDashboardSubject(creditScore, quote, List.copyOf(activeLoans), false));
        });
    }

    private String profileLore(MenuContext ctx) {
        LoanDashboardSubject subject = subject(ctx);
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        BigDecimal interestPct = subject.quote().interestRate().multiply(BigDecimal.valueOf(100));
        String limit = subject.quote().limit().setScale(0, RoundingMode.HALF_UP).toPlainString();
        List<String> lines = new ArrayList<>();
        lines.add(resolve(
                viewer,
                EconomyMessageKey.LOAN_GUI_PROFILE_SCORE,
                Map.of("score", Long.toString(subject.creditScore().score()))));
        lines.add(resolve(
                viewer,
                EconomyMessageKey.LOAN_GUI_PROFILE_INTEREST,
                Map.of("rate", interestPct.setScale(1, RoundingMode.HALF_UP).toPlainString())));
        lines.add("");
        lines.add(resolve(viewer, EconomyMessageKey.LOAN_GUI_PROFILE_LIMITS_HEADER));
        for (Currency currency : currencies.all()) {
            lines.add(resolve(
                    viewer,
                    EconomyMessageKey.LOAN_GUI_PROFILE_LIMIT_ROW,
                    Map.of("currency", currency.id().value(), "limit", limit)));
        }
        return String.join("\n", lines);
    }

    private String entryName(MenuContext ctx) {
        Loan loan = ctx.entry(Loan.class);
        return resolve(
                BukkitRefs.toRef(ctx.viewer()), EconomyMessageKey.LOAN_GUI_LOAN_NAME, Map.of("id", shortId(loan)));
    }

    private String entryLore(MenuContext ctx) {
        Loan loan = ctx.entry(Loan.class);
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        String currency = loan.principal().currency().id().value();
        List<String> lines = new ArrayList<>();
        lines.add(resolve(
                viewer,
                EconomyMessageKey.LOAN_GUI_LOAN_PRINCIPAL,
                Map.of("amount", loan.principal().amount().toPlainString(), "currency", currency)));
        lines.add(resolve(
                viewer,
                EconomyMessageKey.LOAN_GUI_LOAN_REMAINING,
                Map.of("amount", loan.remainingAmount().amount().toPlainString(), "currency", currency)));
        lines.add(resolve(
                viewer, EconomyMessageKey.LOAN_GUI_LOAN_INTEREST, Map.of("rate", percent(loan.interestRate()))));
        lines.add(resolve(
                viewer,
                EconomyMessageKey.LOAN_GUI_LOAN_INSTALLMENTS_LEFT,
                Map.of("count", Integer.toString(loan.remainingInstallments()))));
        lines.add(resolve(
                viewer,
                EconomyMessageKey.LOAN_GUI_LOAN_INSTALLMENT_PAYOUT,
                Map.of("amount", loan.installmentAmount().amount().toPlainString(), "currency", currency)));
        lines.add(nextDebit(viewer, loan));
        lines.add(resolve(viewer, EconomyMessageKey.LOAN_GUI_LOAN_DIVIDER));
        lines.add(resolve(viewer, EconomyMessageKey.LOAN_GUI_LOAN_HINT_INSTALLMENT));
        lines.add(resolve(viewer, EconomyMessageKey.LOAN_GUI_LOAN_HINT_FULL));
        lines.add(resolve(viewer, EconomyMessageKey.LOAN_GUI_LOAN_HINT_CUSTOM));
        return String.join("\n", lines);
    }

    private String nextDebit(PlayerRef viewer, Loan loan) {
        long remainingMs = loan.nextPaymentAt() - System.currentTimeMillis();
        if (remainingMs <= 0) {
            return resolve(viewer, EconomyMessageKey.LOAN_GUI_LOAN_NEXT_DEBIT_OVERDUE);
        }
        long hours = remainingMs / (60 * 60 * 1000);
        long mins = (remainingMs % (60 * 60 * 1000)) / (60 * 1000);
        String remaining = messages.fragment(
                viewer,
                EconomyMessageKey.LOAN_GUI_LOAN_NEXT_DEBIT_REMAINING,
                Map.of("hours", Long.toString(hours), "minutes", Long.toString(mins)));
        return resolve(viewer, EconomyMessageKey.LOAN_GUI_LOAN_NEXT_DEBIT, Map.of("remaining", remaining));
    }

    private void onEntryClick(MenuActionContext ctx) {
        Player player = ctx.player();
        Loan loan = ctx.entry(Loan.class);
        ClickKind kind = ctx.clickKind();
        if (kind == ClickKind.SHIFT_LEFT
                || kind == ClickKind.SHIFT_RIGHT
                || ctx.subject(LoanDashboardSubject.class).customNext()) {
            promptCustomRepayment(player, loan);
            return;
        }
        if (kind == ClickKind.RIGHT) {
            applyRepayment(
                    player,
                    loan,
                    loan.remainingAmount(),
                    EconomyMessageKey.LOAN_GUI_PAID_OFF,
                    EconomyMessageKey.LOAN_GUI_PAID_OFF_FAILED);
            return;
        }
        applyRepayment(
                player,
                loan,
                viewerRef -> loanService.payInstallment(viewerRef, loan.id()),
                EconomyMessageKey.LOAN_GUI_INSTALLMENT_PAID,
                EconomyMessageKey.LOAN_GUI_INSTALLMENT_FAILED);
    }

    private void toggleCustom(MenuActionContext ctx) {
        LoanDashboardSubject subject = ctx.subject(LoanDashboardSubject.class);
        menus.open(ctx.player(), SPEC_ID, subject.withCustomNext(!subject.customNext()));
    }

    private void promptCustomRepayment(Player player, Loan loan) {
        PlayerRef viewerRef = new PlayerRef(player.getUniqueId(), player.getName());
        Currency currency = loan.remainingAmount().currency();
        textInput.prompt(
                player,
                InputRequest.of(
                        "loan.repay-custom",
                        EconomyMessageKey.LOAN_GUI_CUSTOM_PROMPT.key(),
                        Map.of("id", shortId(loan))),
                amountStr -> applyCustomRepayment(player, viewerRef, loan, currency, amountStr),
                () -> open(player));
    }

    void applyCustomRepayment(Player player, PlayerRef viewerRef, Loan loan, Currency currency, String amountStr) {
        Result<Money, AmountParseError> parsed = AmountParser.parse(amountStr, currency);
        if (parsed.isErr()) {
            notifier.send(viewerRef, EconomyMessageKey.LOAN_GUI_INVALID_AMOUNT);
            open(player);
            return;
        }
        applyRepayment(
                player,
                loan,
                parsed.orElseThrow(),
                EconomyMessageKey.LOAN_GUI_CUSTOM_PAID,
                EconomyMessageKey.LOAN_GUI_PAYMENT_FAILED);
    }

    private void applyRepayment(
            Player player, Loan loan, Money amount, EconomyMessageKey okKey, EconomyMessageKey errKey) {
        applyRepayment(
                player,
                loan,
                viewerRef ->
                        loanService.payInstallment(viewerRef, loan.id(), amount).map(paid -> amount),
                okKey,
                errKey);
    }

    private void applyRepayment(
            Player player,
            Loan loan,
            Function<PlayerRef, Result<Money, LoanError>> pay,
            EconomyMessageKey okKey,
            EconomyMessageKey errKey) {
        PlayerRef viewerRef = new PlayerRef(player.getUniqueId(), player.getName());
        Currency currency = loan.remainingAmount().currency();
        scheduler.async(() -> {
            Result<Money, LoanError> res = pay.apply(viewerRef);
            scheduler.onEntity(viewerRef, () -> {
                if (res.isOk()) {
                    notifier.send(
                            viewerRef,
                            okKey,
                            Map.of(
                                    "amount", res.orElseThrow().amount().toPlainString(),
                                    "currency", currency.id().value()));
                } else {
                    notifier.send(viewerRef, errKey);
                }
                open(player);
            });
        });
    }

    private LoanDashboardSubject subject(MenuContext ctx) {
        return ctx.subject(LoanDashboardSubject.class);
    }

    private String resolve(MenuContext ctx, EconomyMessageKey key) {
        return resolve(BukkitRefs.toRef(ctx.viewer()), key);
    }

    private String resolve(PlayerRef viewer, EconomyMessageKey key) {
        return messages.resolve(viewer, key, Map.of());
    }

    private String resolve(PlayerRef viewer, EconomyMessageKey key, Map<String, String> placeholders) {
        return messages.resolve(viewer, key, placeholders);
    }

    private static String shortId(Loan loan) {
        return loan.id().substring(Math.max(0, loan.id().length() - 8));
    }

    private static String percent(BigDecimal rate) {
        return rate.multiply(BigDecimal.valueOf(100))
                .setScale(1, RoundingMode.HALF_UP)
                .toPlainString();
    }

    public record LoanDashboardSubject(
            Loan.CreditScore creditScore, LoanService.LoanQuote quote, List<Loan> loans, boolean customNext) {

        public LoanDashboardSubject {
            Objects.requireNonNull(creditScore, "creditScore");
            Objects.requireNonNull(quote, "quote");
            loans = List.copyOf(loans);
        }

        public LoanDashboardSubject withCustomNext(boolean armed) {
            return new LoanDashboardSubject(creditScore, quote, loans, armed);
        }
    }
}
