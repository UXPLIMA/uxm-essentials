package com.uxplima.uxmessentials.economy.adapter;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.plugin.ServicePriority;

import com.uxplima.uxmessentials.economy.application.AmountFormat;
import com.uxplima.uxmessentials.economy.application.Worth;
import com.uxplima.uxmessentials.economy.application.WorthTable;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyId;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.Denomination;
import com.uxplima.uxmessentials.economy.domain.ExchangeRate;
import com.uxplima.uxmessentials.economy.domain.ExchangeRegistry;
import com.uxplima.uxmessentials.shared.application.permission.EconomyPermissions;
import com.uxplima.uxmessentials.shared.application.permission.RenamedPermissions;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EconomyConfig {

    private final ConfigStore config;

    public EconomyConfig(ConfigStore config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public CurrencyRegistry currencies() {
        CurrencyId defaultId = CurrencyId.of(config.getString("wallet.default-currency", "coins"));
        List<String> keys = config.getKeys("currencies");
        if (keys.isEmpty()) {
            keys = List.of(defaultId.value());
        }
        List<Currency> list = new java.util.ArrayList<>();
        for (String key : keys) {
            CurrencyId id = CurrencyId.of(key);
            Currency.Builder builder = Currency.builder(id)
                    .symbol(config.getString("currencies." + key + ".symbol", "$"))
                    .plural(config.getString("currencies." + key + ".plural", key))
                    .format(config.getString("currencies." + key + ".format", "#,##0.00"))
                    .precision(config.getInt("currencies." + key + ".precision", 2))
                    .starting(decimal("currencies." + key + ".starting", "wallet.starting-balance", "0"))
                    .min(decimal("currencies." + key + ".min-balance", "wallet.min-balance", "0"))
                    .max(decimal("currencies." + key + ".max-balance", "wallet.max-balance", "1000000000000"))
                    .minPay(decimal("currencies." + key + ".min-pay", "pay.min-pay", "0.01"))
                    .iconMaterial(config.getString("currencies." + key + ".icon-material", ""))
                    .transferAllowed(config.getBoolean("currencies." + key + ".transfer-allowed", true))
                    .exchangeAllowed(config.getBoolean("currencies." + key + ".exchange-allowed", true))
                    .leaderboardEnabled(config.getBoolean("currencies." + key + ".leaderboard-enabled", true))
                    .permissionRequired(config.getBoolean("currencies." + key + ".permission-required", false))
                    .backendId(config.getString("currencies." + key + ".backend", "native"));
            BigDecimal confirm = optionalConfirmThreshold(id);
            if (confirm != null) {
                builder.confirmThreshold(confirm);
            }

            boolean physical = config.getBoolean("currencies." + key + ".physical", false);
            builder.physical(physical);

            if (physical) {
                java.util.List<Denomination> denominations = new java.util.ArrayList<>();
                for (String denomKey : config.getKeys("currencies." + key + ".denominations")) {
                    String pathPrefix = "currencies." + key + ".denominations." + denomKey;
                    BigDecimal val = new BigDecimal(
                            config.getString(pathPrefix + ".value", "1").strip());
                    String material = config.getString(pathPrefix + ".material", "EMERALD");
                    String displayName = config.getString(pathPrefix + ".display-name", denomKey);
                    int customModelDataVal = config.getInt(pathPrefix + ".custom-model-data", -1);
                    Integer customModelData = customModelDataVal >= 0 ? customModelDataVal : null;

                    denominations.add(new Denomination(val, material, displayName, customModelData));
                }
                builder.denominations(denominations);
            }

            list.add(builder.build());
        }
        return CurrencyRegistry.of(list, defaultId);
    }

    public ExchangeRegistry exchangeRegistry() {
        List<ExchangeRate> rates = new java.util.ArrayList<>();
        for (String token : config.getStringList("exchange.rates", List.of())) {
            parseExchangeRate(token).ifPresent(rates::add);
        }
        return new ExchangeRegistry(rates);
    }

    private static java.util.Optional<ExchangeRate> parseExchangeRate(String token) {
        List<String> parts = com.google.common.base.Splitter.on(':').splitToList(token);
        if (parts.size() < 3 || parts.size() > 4) {
            return java.util.Optional.empty();
        }
        try {
            CurrencyId source = CurrencyId.of(parts.get(0).strip());
            CurrencyId target = CurrencyId.of(parts.get(1).strip());
            BigDecimal rate = new BigDecimal(parts.get(2).strip());
            BigDecimal feePercent =
                    parts.size() == 4 ? new BigDecimal(parts.get(3).strip()) : BigDecimal.ZERO;
            return java.util.Optional.of(new ExchangeRate(source, target, rate, feePercent));
        } catch (Exception ignored) {
            return java.util.Optional.empty();
        }
    }

    public WorthTable worthTable(
            CurrencyRegistry currencies, com.uxplima.uxmessentials.shared.application.port.Logger log) {
        String defaultCurrency = currencies.defaultCurrency().id().value();
        Map<String, Worth> prices = new HashMap<>();
        for (String token : config.getStringList("worth.items", List.of())) {
            parseWorth(token, defaultCurrency, currencies, log)
                    .ifPresent(entry -> prices.put(entry.material(), entry.worth()));
        }
        return new WorthTable(prices);
    }

    private static java.util.Optional<WorthEntry> parseWorth(
            String token,
            String defaultCurrency,
            CurrencyRegistry currencies,
            com.uxplima.uxmessentials.shared.application.port.Logger log) {
        int firstSplit = token.indexOf(':');
        if (firstSplit <= 0 || firstSplit == token.length() - 1) {
            return java.util.Optional.empty();
        }
        String material = token.substring(0, firstSplit).strip();
        if (material.isEmpty()) {
            return java.util.Optional.empty();
        }
        try {
            java.util.List<String> worthFields =
                    com.google.common.base.Splitter.on(':').trimResults().splitToList(token.substring(firstSplit + 1));
            java.util.List<String> priceAndCurrency = com.google.common.base.Splitter.on(' ')
                    .omitEmptyStrings()
                    .trimResults()
                    .splitToList(worthFields.get(0));
            if (priceAndCurrency.isEmpty()) {
                return java.util.Optional.empty();
            }
            BigDecimal amount = new BigDecimal(priceAndCurrency.get(0));
            if (amount.signum() <= 0) {
                return java.util.Optional.empty();
            }
            String currency = pickCurrency(worthFields, priceAndCurrency, defaultCurrency);
            currency = resolveCurrency(material, currency, defaultCurrency, currencies, log);
            return java.util.Optional.of(new WorthEntry(material, Worth.of(amount, currency)));
        } catch (Exception notANumber) {
            return java.util.Optional.empty();
        }
    }

    private static String pickCurrency(
            java.util.List<String> worthFields, java.util.List<String> priceAndCurrency, String defaultCurrency) {
        if (worthFields.size() > 1 && !worthFields.get(1).isBlank()) {
            return worthFields.get(1).toLowerCase(java.util.Locale.ROOT);
        }
        if (priceAndCurrency.size() > 1) {
            return priceAndCurrency.get(1).toLowerCase(java.util.Locale.ROOT);
        }
        return defaultCurrency;
    }

    private static String resolveCurrency(
            String material,
            String currency,
            String defaultCurrency,
            CurrencyRegistry currencies,
            com.uxplima.uxmessentials.shared.application.port.Logger log) {
        if (currency.equalsIgnoreCase(defaultCurrency)
                || currencies.find(CurrencyId.of(currency)).isPresent()) {
            return currency;
        }
        log.warn(
                "Worth entry for {} names unknown currency '{}'; pricing it in the default currency '{}' instead",
                material,
                currency,
                defaultCurrency);
        return defaultCurrency;
    }

    private record WorthEntry(String material, Worth worth) {}

    public ServicePriority registerPriority() {
        String raw = config.getString("provider.priority", "Normal");
        try {
            return ServicePriority.valueOf(capitalise(raw));
        } catch (IllegalArgumentException unknown) {
            return ServicePriority.Normal;
        }
    }

    public boolean registerProvider() {
        return config.getBoolean("provider.register", true);
    }

    public boolean allowNonAtomicRecurring() {
        return config.getBoolean("allow-nonatomic-recurring", false);
    }

    public boolean payToggleDefault() {
        return config.getBoolean("pay.toggle-default", true);
    }

    public AmountFormat amountFormat() {
        return AmountFormat.fromConfig(config.getString("amount-format", AmountFormat.FULL.token()));
    }

    public Duration confirmTimeout() {
        return Duration.ofMillis(Math.max(1_000L, config.getLong("pay.confirm-timeout-ms", 30_000L)));
    }

    public int baltopPageSize() {
        return Math.max(1, config.getInt("baltop.page-size", 10));
    }

    public Duration baltopCacheTtl() {
        return Duration.ofMillis(Math.max(1_000L, config.getLong("baltop.cache-ttl-ms", 60_000L)));
    }

    public int baltopCapacity() {
        return Math.max(baltopPageSize(), config.getInt("baltop.snapshot-capacity", 100));
    }

    public String baltopExemptNode() {
        return RenamedPermissions.current(
                config.getString("baltop.exempt-permission", EconomyPermissions.ECONOMY_BALTOP_EXEMPT));
    }

    public boolean baltopExcludeBanned() {
        return config.getBoolean("baltop.exclude-banned", false);
    }

    public BigDecimal baltopMinBalance() {
        return bigDecimal("baltop.min-balance", BigDecimal.ZERO).max(BigDecimal.ZERO);
    }

    public Duration writeDebounce() {
        return Duration.ofMillis(Math.max(50L, config.getLong("persistence.write-debounce-ms", 250L)));
    }

    public Duration batchFlush() {
        return Duration.ofMillis(Math.max(100L, config.getLong("persistence.batch-flush-ms", 1_000L)));
    }

    private @org.jspecify.annotations.Nullable BigDecimal optionalConfirmThreshold(CurrencyId id) {
        String raw = config.getString("currencies." + id.value() + ".confirm-threshold", "");
        String fallback = config.getString("pay.confirm-threshold", "");
        String chosen = raw.isEmpty() ? fallback : raw;
        if (chosen.isEmpty()) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(chosen.strip());
            return value.signum() < 0 ? null : value;
        } catch (NumberFormatException notANumber) {
            return null;
        }
    }

    private BigDecimal decimal(String specificPath, String fallbackPath, String hardDefault) {
        String raw = config.getString(specificPath, "");
        if (raw.isEmpty()) {
            raw = config.getString(fallbackPath, hardDefault);
        }
        try {
            return new BigDecimal(raw.strip());
        } catch (NumberFormatException notANumber) {
            return new BigDecimal(hardDefault);
        }
    }

    private static String capitalise(String value) {
        String trimmed = value.strip();
        return trimmed.isEmpty() ? trimmed : Character.toUpperCase(trimmed.charAt(0)) + trimmed.substring(1);
    }

    public boolean banknotesEnabled() {
        return config.getBoolean("banknotes.enabled", true);
    }

    public boolean bankEnabled() {
        return config.getBoolean("bank.enabled", true);
    }

    public boolean loansEnabled() {
        return config.getBoolean("loans.enabled", true);
    }

    public Duration loanSweepInterval() {
        return Duration.ofSeconds(Math.max(60L, config.getLong("loans.auto-repay-sweep-seconds", 600L)));
    }

    public com.uxplima.uxmessentials.economy.application.LoanPolicy loanPolicy() {
        com.uxplima.uxmessentials.economy.application.LoanPolicy defaults =
                com.uxplima.uxmessentials.economy.application.LoanPolicy.defaults();
        BigDecimal limitMultiplier = bigDecimal("loans.limit-multiplier", defaults.limitMultiplier());
        BigDecimal interestMax = bigDecimal("loans.interest-max", defaults.interestMax());
        BigDecimal interestSpan = bigDecimal("loans.interest-span", defaults.interestSpan());
        long cycleHours = Math.max(1L, config.getLong("loans.installment-cycle-hours", 24L));
        int onTimeManual = config.getInt("loans.score-on-time-manual", defaults.onTimeManualDelta());
        int onTimeAuto = config.getInt("loans.score-on-time-auto", defaults.onTimeAutoDelta());
        int missed = config.getInt("loans.score-missed", defaults.missedDelta());
        int scoreFloor = Math.max(0, config.getInt("loans.score-floor", defaults.scoreFloor()));
        int scoreCeiling = Math.max(scoreFloor, config.getInt("loans.score-ceiling", defaults.scoreCeiling()));
        return new com.uxplima.uxmessentials.economy.application.LoanPolicy(
                limitMultiplier,
                interestMax,
                interestSpan,
                java.time.Duration.ofHours(cycleHours),
                onTimeManual,
                onTimeAuto,
                missed,
                scoreFloor,
                scoreCeiling);
    }

    public com.uxplima.uxmessentials.economy.application.TaxPolicy taxPolicy() {
        boolean enabled = config.getBoolean("pay.tax.enabled", false);
        BigDecimal percent = bigDecimal("pay.tax.percent", BigDecimal.ZERO).max(BigDecimal.ZERO);
        BigDecimal flat = bigDecimal("pay.tax.flat", BigDecimal.ZERO).max(BigDecimal.ZERO);
        return new com.uxplima.uxmessentials.economy.application.TaxPolicy(enabled, percent, flat);
    }

    public String taxBypassNode() {
        return RenamedPermissions.current(
                config.getString("pay.tax.bypass-permission", EconomyPermissions.ECONOMY_TAX_BYPASS));
    }

    public java.util.Optional<com.uxplima.uxmessentials.shared.domain.PlayerRef> taxSinkAccount() {
        String raw = config.getString("pay.tax.sink", "void").strip();
        if (!raw.toLowerCase(java.util.Locale.ROOT).startsWith("account:")) {
            return java.util.Optional.empty();
        }
        try {
            java.util.UUID uuid =
                    java.util.UUID.fromString(raw.substring("account:".length()).strip());
            return java.util.Optional.of(new com.uxplima.uxmessentials.shared.domain.PlayerRef(uuid, "tax-account"));
        } catch (IllegalArgumentException badUuid) {
            return java.util.Optional.empty();
        }
    }

    public boolean maintenanceEnabled() {
        return config.getBoolean("maintenance.enabled", false);
    }

    public Duration maintenanceInterval() {
        return Duration.ofHours(Math.max(1L, config.getLong("maintenance.run-interval-hours", 24L)));
    }

    public long maintenancePurgeInactiveDays() {
        return Math.max(1L, config.getLong("maintenance.purge-inactive-days", 90L));
    }

    public long maintenancePruneTransactionDays() {
        return Math.max(1L, config.getLong("maintenance.prune-transactions-days", 90L));
    }

    public boolean maintenanceDryRun() {
        return config.getBoolean("maintenance.dry-run", true);
    }

    public com.uxplima.uxmessentials.economy.application.BankInterestPolicy bankInterestPolicy() {
        boolean enabled = config.getBoolean("bank.interest.enabled", false);
        Duration interval = Duration.ofHours(Math.max(1L, config.getLong("bank.interest.interval-hours", 24L)));
        List<com.uxplima.uxmessentials.economy.application.BankInterestPolicy.Tier> tiers = new java.util.ArrayList<>();
        for (String token : config.getStringList("bank.interest.tiers", List.of())) {
            parseTier(token).ifPresent(tiers::add);
        }
        return new com.uxplima.uxmessentials.economy.application.BankInterestPolicy(enabled, interval, tiers);
    }

    private static java.util.Optional<com.uxplima.uxmessentials.economy.application.BankInterestPolicy.Tier> parseTier(
            String token) {
        List<String> parts = com.google.common.base.Splitter.on(':').splitToList(token);
        if (parts.size() != 2) {
            return java.util.Optional.empty();
        }
        try {
            return java.util.Optional.of(new com.uxplima.uxmessentials.economy.application.BankInterestPolicy.Tier(
                    new BigDecimal(parts.get(0).strip()),
                    new BigDecimal(parts.get(1).strip())));
        } catch (NumberFormatException malformed) {
            return java.util.Optional.empty();
        }
    }

    private BigDecimal bigDecimal(String path, BigDecimal fallback) {
        String raw = config.getString(path, "").strip();
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException notANumber) {
            return fallback;
        }
    }

    public boolean exchangeEnabled() {
        return config.getBoolean("exchange.enabled", true);
    }

    public boolean worthEnabled() {
        return config.getBoolean("worth.enabled", true);
    }

    public boolean shopWorthFallbackEnabled() {
        return config.getBoolean("worth.economyshopgui-fallback", true);
    }

    public boolean commandCostsEnabled() {
        return config.getBoolean("command-costs-enabled", true);
    }

    public boolean salaryEnabled() {
        return config.getBoolean("salary.enabled", false);
    }

    public java.time.Duration salaryInterval() {
        long seconds = config.getLong("salary.interval-seconds", 3600L);
        return java.time.Duration.ofSeconds(Math.max(1L, seconds));
    }

    public long salaryDefaultAmount() {
        return Math.max(0L, config.getLong("salary.default-amount", 100L));
    }

    public boolean operationLogEnabled() {
        return config.getBoolean("logs.file-enabled", false);
    }

    public boolean dailyRewardEnabled() {
        return config.getBoolean("daily-reward.enabled", false);
    }

    public BigDecimal dailyRewardAmount() {
        return bigDecimal("daily-reward.amount", BigDecimal.ZERO).max(BigDecimal.ZERO);
    }

    public Duration dailyRewardCooldown() {
        return Duration.ofHours(Math.max(1L, config.getLong("daily-reward.cooldown-hours", 24L)));
    }

    public Currency dailyRewardCurrency(CurrencyRegistry currencies) {
        String id = config.getString("daily-reward.currency", "").strip();
        if (id.isEmpty()) {
            return currencies.defaultCurrency();
        }
        return currencies.find(CurrencyId.of(id)).orElseGet(currencies::defaultCurrency);
    }

    public boolean fraudEnabled() {
        return config.getBoolean("fraud-detection.enabled", false);
    }

    public String fraudWebhookUrl() {
        return config.getString("fraud-detection.webhook-url", "");
    }

    public BigDecimal fraudSingleLimit() {
        try {
            return new BigDecimal(
                    config.getString("fraud-detection.single-limit", "1000000").strip());
        } catch (NumberFormatException notANumber) {
            return new BigDecimal("1000000");
        }
    }

    public long fraudVelocitySeconds() {
        return Math.max(1L, config.getLong("fraud-detection.velocity-seconds", 60L));
    }

    public BigDecimal fraudVelocityLimit() {
        try {
            return new BigDecimal(config.getString("fraud-detection.velocity-limit", "5000000")
                    .strip());
        } catch (NumberFormatException notANumber) {
            return new BigDecimal("5000000");
        }
    }

    public boolean walletGuiEnabled() {
        return config.getBoolean("wallet.gui-enabled", true);
    }

    public java.time.ZoneId historyTimeZone() {
        String raw = config.getString("gui.timezone", "UTC").strip();
        try {
            return java.time.ZoneId.of(raw.isEmpty() ? "UTC" : raw);
        } catch (java.time.DateTimeException unknownZone) {
            return java.time.ZoneOffset.UTC;
        }
    }

    public record CommandCost(BigDecimal amount, String currencyId) {}

    public Map<String, CommandCost> commandCosts() {
        String defaultCurrency = config.getString("wallet.default-currency", "coins");
        Map<String, CommandCost> costs = new HashMap<>();
        for (String token : config.getStringList("command-costs", List.of())) {
            int split = token.lastIndexOf(':');
            if (split <= 0 || split == token.length() - 1) {
                continue;
            }
            String command = token.substring(0, split).strip().toLowerCase(java.util.Locale.ROOT);
            if (command.startsWith("/")) {
                command = command.substring(1);
            }
            try {
                String costPart = token.substring(split + 1).strip();
                java.util.List<String> parts = com.google.common.base.Splitter.on(' ')
                        .omitEmptyStrings()
                        .trimResults()
                        .splitToList(costPart);
                if (parts.isEmpty()) {
                    continue;
                }
                BigDecimal cost = new BigDecimal(parts.get(0));
                if (cost.signum() >= 0) {
                    String currency =
                            parts.size() > 1 ? parts.get(1).toLowerCase(java.util.Locale.ROOT) : defaultCurrency;
                    costs.put(command, new CommandCost(cost, currency));
                }
            } catch (Exception notANumber) {
                // ignored
            }
        }
        return costs;
    }
}
