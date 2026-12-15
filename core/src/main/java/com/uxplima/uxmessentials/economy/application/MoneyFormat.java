package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;

public final class MoneyFormat {

    private static final BigDecimal THOUSAND = new BigDecimal("1000");
    private static final String[] SUFFIXES = {"", "K", "M", "B", "T"};

    private MoneyFormat() {}

    public static String amount(Money money) {
        return amount(money, AmountFormat.FULL);
    }

    public static String withSymbol(Money money) {
        return withSymbol(money, AmountFormat.FULL);
    }

    public static String amount(Money money, AmountFormat style) {
        Objects.requireNonNull(money, "money");
        Objects.requireNonNull(style, "style");
        return style == AmountFormat.COMPACT ? compact(money) : full(money);
    }

    public static String withSymbol(Money money, AmountFormat style) {
        return Objects.requireNonNull(money, "money").currency().symbol() + amount(money, style);
    }

    private static String full(Money money) {
        Currency currency = money.currency();
        DecimalFormat format = new DecimalFormat(currency.format(), DecimalFormatSymbols.getInstance(Locale.ROOT));
        format.setParseBigDecimal(true);
        return format.format(money.amount());
    }

    private static String compact(Money money) {
        BigDecimal magnitude = money.amount().abs();
        int tier = 0;
        BigDecimal scaled = magnitude;
        while (tier < SUFFIXES.length - 1 && scaled.compareTo(THOUSAND) >= 0) {
            scaled = scaled.divide(THOUSAND);
            tier++;
        }
        String sign = money.amount().signum() < 0 ? "-" : "";
        return sign + trim(scaled) + SUFFIXES[tier];
    }

    private static String trim(BigDecimal scaled) {
        BigDecimal rounded = scaled.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        return rounded.scale() <= 0 ? rounded.toBigInteger().toString() : rounded.toPlainString();
    }
}
