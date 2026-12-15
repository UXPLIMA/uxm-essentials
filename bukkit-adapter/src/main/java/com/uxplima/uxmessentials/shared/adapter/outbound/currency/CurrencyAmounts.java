package com.uxplima.uxmessentials.shared.adapter.outbound.currency;

final class CurrencyAmounts {

    private CurrencyAmounts() {}

    static String plain(double amount) {
        if (Double.isFinite(amount) && amount == Math.rint(amount)) {
            return Long.toString((long) amount);
        }
        return Double.toString(amount);
    }
}
