package com.uxplima.uxmessentials.economy.domain;

import java.math.BigDecimal;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.Result;

public final class AmountParser {

    private static final BigDecimal THOUSAND = new BigDecimal("1000");
    private static final BigDecimal MILLION = new BigDecimal("1000000");
    private static final BigDecimal BILLION = new BigDecimal("1000000000");
    private static final BigDecimal TRILLION = new BigDecimal("1000000000000");
    private static final BigDecimal QUADRILLION = new BigDecimal("1000000000000000");

    private AmountParser() {}

    public static Result<Money, AmountParseError> parse(String raw, Currency currency) {
        Objects.requireNonNull(raw, "raw");
        Objects.requireNonNull(currency, "currency");
        BigDecimal magnitude = figure(raw.strip());
        if (magnitude == null) {
            return Result.err(AmountParseError.NOT_A_NUMBER);
        }
        if (magnitude.signum() <= 0) {
            return Result.err(AmountParseError.NOT_POSITIVE);
        }
        BigDecimal clamped = clamp(currency.normalize(magnitude), currency);
        if (clamped.signum() <= 0) {
            return Result.err(AmountParseError.NOT_POSITIVE);
        }
        return Result.ok(Money.of(currency, clamped));
    }

    private static @org.jspecify.annotations.Nullable BigDecimal figure(String token) {
        if (token.isEmpty()) {
            return null;
        }
        BigDecimal multiplier = suffixMultiplier(token);
        String digits = multiplier == null ? token : token.substring(0, token.length() - 1);
        String normalised = normaliseSeparators(digits);
        BigDecimal base = normalised == null ? null : decimal(normalised);
        if (base == null) {
            return null;
        }
        return multiplier == null ? base : base.multiply(multiplier);
    }

    private static @org.jspecify.annotations.Nullable BigDecimal suffixMultiplier(String token) {
        return switch (Character.toLowerCase(token.charAt(token.length() - 1))) {
            case 'k' -> THOUSAND;
            case 'm' -> MILLION;
            case 'b' -> BILLION;
            case 't' -> TRILLION;
            case 'q' -> QUADRILLION;
            default -> null;
        };
    }

    private static @org.jspecify.annotations.Nullable String normaliseSeparators(String digits) {
        int lastComma = digits.lastIndexOf(',');
        int lastDot = digits.lastIndexOf('.');
        if (lastComma < 0 && lastDot < 0) {
            return digits;
        }
        if (lastComma >= 0 && lastDot >= 0) {
            char decimal = lastComma > lastDot ? ',' : '.';
            return stripGrouping(digits, decimal);
        }
        return resolveSingleSeparator(digits, lastComma >= 0 ? ',' : '.');
    }

    private static @org.jspecify.annotations.Nullable String resolveSingleSeparator(String digits, char separator) {
        if (isGrouped(digits, separator)) {
            return digits.replace(String.valueOf(separator), "");
        }
        if (digits.indexOf(separator) != digits.lastIndexOf(separator)) {
            return null;
        }
        return digits.replace(separator, '.');
    }

    private static @org.jspecify.annotations.Nullable String stripGrouping(String digits, char decimal) {
        char grouping = decimal == ',' ? '.' : ',';
        String integerPart = digits.substring(0, digits.lastIndexOf(decimal));
        if (!isGrouped(integerPart, grouping)) {
            return null;
        }
        return digits.replace(String.valueOf(grouping), "").replace(decimal, '.');
    }

    private static boolean isGrouped(String digits, char separator) {
        String[] groups = digits.split(java.util.regex.Pattern.quote(String.valueOf(separator)), -1);
        if (groups.length < 2 || groups[0].isEmpty() || groups[0].length() > 3 || groups[0].charAt(0) == '0') {
            return false;
        }
        for (int i = 1; i < groups.length; i++) {
            if (groups[i].length() != 3) {
                return false;
            }
        }
        return true;
    }

    private static @org.jspecify.annotations.Nullable BigDecimal decimal(String value) {
        if (value.isEmpty() || ".".equals(value)) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException notANumber) {
            return null;
        }
    }

    private static BigDecimal clamp(BigDecimal amount, Currency currency) {
        if (amount.compareTo(currency.max()) > 0) {
            return currency.max();
        }
        if (amount.compareTo(currency.min()) < 0) {
            return currency.min();
        }
        return amount;
    }
}
