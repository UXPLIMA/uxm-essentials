package com.uxplima.uxmessentials.economy.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public final class Currency {

    private final CurrencyId id;
    private final String symbol;
    private final String plural;
    private final String format;
    private final int precision;
    private final BigDecimal min;
    private final BigDecimal max;
    private final BigDecimal starting;
    private final BigDecimal minPay;
    private final @Nullable BigDecimal confirmThreshold;
    private final boolean physical;
    private final java.util.List<Denomination> denominations;
    private final @Nullable String iconMaterial;
    private final boolean transferAllowed;
    private final boolean exchangeAllowed;
    private final boolean leaderboardEnabled;
    private final boolean permissionRequired;
    private final String backendId;

    private Currency(Builder builder) {
        this.id = builder.id;
        this.symbol = builder.symbol;
        this.plural = builder.plural;
        this.format = builder.format;
        this.precision = builder.precision;
        this.min = scale(builder.min, builder.precision);
        this.max = scale(builder.max, builder.precision);
        this.starting = scale(builder.starting, builder.precision);
        this.minPay = scale(builder.minPay, builder.precision);
        this.confirmThreshold =
                builder.confirmThreshold == null ? null : scale(builder.confirmThreshold, builder.precision);
        this.physical = builder.physical;
        this.denominations = java.util.List.copyOf(builder.denominations);
        this.iconMaterial = builder.iconMaterial;
        this.transferAllowed = builder.transferAllowed;
        this.exchangeAllowed = builder.exchangeAllowed;
        this.leaderboardEnabled = builder.leaderboardEnabled;
        this.permissionRequired = builder.permissionRequired;
        this.backendId = builder.backendId;
        if (this.min.compareTo(this.max) > 0) {
            throw new IllegalArgumentException("min-balance must not exceed max-balance for currency " + id);
        }
        if (this.starting.compareTo(this.min) < 0 || this.starting.compareTo(this.max) > 0) {
            throw new IllegalArgumentException("starting balance is outside [min,max] for currency " + id);
        }
    }

    public static Builder builder(CurrencyId id) {
        return new Builder(Objects.requireNonNull(id, "id"));
    }

    public CurrencyId id() {
        return id;
    }

    public String symbol() {
        return symbol;
    }

    public String plural() {
        return plural;
    }

    public String format() {
        return format;
    }

    public int precision() {
        return precision;
    }

    public BigDecimal min() {
        return min;
    }

    public BigDecimal max() {
        return max;
    }

    public BigDecimal starting() {
        return starting;
    }

    public BigDecimal minPay() {
        return minPay;
    }

    public boolean requiresConfirm(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount");
        return confirmThreshold != null && amount.compareTo(confirmThreshold) > 0;
    }

    public boolean isPhysical() {
        return physical;
    }

    public java.util.List<Denomination> denominations() {
        return denominations;
    }

    public java.util.Optional<String> iconMaterial() {
        return java.util.Optional.ofNullable(iconMaterial);
    }

    public boolean transferAllowed() {
        return transferAllowed;
    }

    public boolean exchangeAllowed() {
        return exchangeAllowed;
    }

    public boolean leaderboardEnabled() {
        return leaderboardEnabled;
    }

    public boolean permissionRequired() {
        return permissionRequired;
    }

    public String backendId() {
        return backendId;
    }

    public BigDecimal normalize(BigDecimal amount) {
        return scale(Objects.requireNonNull(amount, "amount"), precision);
    }

    private static BigDecimal scale(BigDecimal value, int precision) {
        return value.setScale(precision, RoundingMode.HALF_UP);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Currency currency && id.equals(currency.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id.value();
    }

    public static final class Builder {

        private final CurrencyId id;
        private String symbol = "$";
        private String plural;
        private String format = "#,##0.00";
        private int precision = 2;
        private BigDecimal min = BigDecimal.ZERO;
        private BigDecimal max = new BigDecimal("1000000000000");
        private BigDecimal starting = BigDecimal.ZERO;
        private BigDecimal minPay = new BigDecimal("0.01");
        private @Nullable BigDecimal confirmThreshold;
        private boolean physical = false;
        private final java.util.List<Denomination> denominations = new java.util.ArrayList<>();
        private @Nullable String iconMaterial;
        private boolean transferAllowed = true;
        private boolean exchangeAllowed = true;
        private boolean leaderboardEnabled = true;
        private boolean permissionRequired = false;
        private String backendId = "native";

        private Builder(CurrencyId id) {
            this.id = id;
            this.plural = id.value();
        }

        public Builder symbol(String symbol) {
            this.symbol = Objects.requireNonNull(symbol, "symbol");
            return this;
        }

        public Builder plural(String plural) {
            this.plural = Objects.requireNonNull(plural, "plural");
            return this;
        }

        public Builder format(String format) {
            this.format = Objects.requireNonNull(format, "format");
            return this;
        }

        public Builder precision(int precision) {
            if (precision < 0) {
                throw new IllegalArgumentException("precision must not be negative: " + precision);
            }
            this.precision = precision;
            return this;
        }

        public Builder min(BigDecimal min) {
            this.min = Objects.requireNonNull(min, "min");
            return this;
        }

        public Builder max(BigDecimal max) {
            this.max = Objects.requireNonNull(max, "max");
            return this;
        }

        public Builder starting(BigDecimal starting) {
            this.starting = Objects.requireNonNull(starting, "starting");
            return this;
        }

        public Builder minPay(BigDecimal minPay) {
            this.minPay = Objects.requireNonNull(minPay, "minPay");
            return this;
        }

        public Builder confirmThreshold(BigDecimal confirmThreshold) {
            this.confirmThreshold = confirmThreshold;
            return this;
        }

        public Builder physical(boolean physical) {
            this.physical = physical;
            return this;
        }

        public Builder denominations(java.util.List<Denomination> denominations) {
            this.denominations.clear();
            this.denominations.addAll(Objects.requireNonNull(denominations, "denominations"));
            return this;
        }

        public Builder iconMaterial(@Nullable String iconMaterial) {
            this.iconMaterial = iconMaterial == null || iconMaterial.isBlank() ? null : iconMaterial.strip();
            return this;
        }

        public Builder transferAllowed(boolean transferAllowed) {
            this.transferAllowed = transferAllowed;
            return this;
        }

        public Builder exchangeAllowed(boolean exchangeAllowed) {
            this.exchangeAllowed = exchangeAllowed;
            return this;
        }

        public Builder leaderboardEnabled(boolean leaderboardEnabled) {
            this.leaderboardEnabled = leaderboardEnabled;
            return this;
        }

        public Builder permissionRequired(boolean permissionRequired) {
            this.permissionRequired = permissionRequired;
            return this;
        }

        public Builder backendId(String backendId) {
            Objects.requireNonNull(backendId, "backendId");
            if (backendId.isBlank()) {
                throw new IllegalArgumentException("backendId must not be blank");
            }
            this.backendId = backendId.strip();
            return this;
        }

        public Currency build() {
            return new Currency(this);
        }
    }
}
