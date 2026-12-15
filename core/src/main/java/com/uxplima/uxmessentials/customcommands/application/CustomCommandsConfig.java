package com.uxplima.uxmessentials.customcommands.application;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;

import com.uxplima.uxmessentials.customcommands.domain.ActionChain;
import com.uxplima.uxmessentials.customcommands.domain.CommandDuration;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;

public record CustomCommandsConfig(
        boolean enabled,
        boolean allowConsoleActions,
        boolean allowOpActions,
        int maxChainDepth,
        Duration maxDelay,
        int maxDelayedSteps,
        boolean logPrivilegedActions,
        String currency,
        FeeBackendPolicy onBackendMissing) {

    private static final Duration DEFAULT_MAX_DELAY = Duration.ofSeconds(60);

    private static final int DEFAULT_MAX_DELAYED_STEPS = 20;

    private static final int DEFAULT_MAX_CHAIN_DEPTH = 5;

    public CustomCommandsConfig {
        Objects.requireNonNull(maxDelay, "maxDelay");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(onBackendMissing, "onBackendMissing");
        maxChainDepth = Math.max(1, maxChainDepth);
        maxDelayedSteps = Math.max(0, maxDelayedSteps);
    }

    private static final String FILE = "modules/customcommands/config.conf";

    public static CustomCommandsConfig from(ConfigStore config, Logger log) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(log, "log");
        return new CustomCommandsConfig(
                config.getBoolean("enabled", true),
                config.getBoolean("allow-console-actions", true),
                config.getBoolean("allow-op-actions", false),
                config.getInt("max-chain-depth", DEFAULT_MAX_CHAIN_DEPTH),
                CommandDuration.parse(config.getString("max-delay", "60s")).orElse(DEFAULT_MAX_DELAY),
                config.getInt("max-delayed-steps", DEFAULT_MAX_DELAYED_STEPS),
                config.getBoolean("log-privileged-actions", true),
                config.getString("default-currency", "vault"),
                feeBackendPolicy(config.getString("on-backend-missing", "allow"), log));
    }

    private static FeeBackendPolicy feeBackendPolicy(String raw, Logger log) {
        return switch (raw.strip().toLowerCase(Locale.ROOT)) {
            case "allow" -> FeeBackendPolicy.ALLOW;
            case "deny" -> FeeBackendPolicy.DENY;
            default -> {
                log.warn(
                        "{}: on-backend-missing = '{}' is not allow or deny; using allow, so priced custom commands"
                                + " run for free while their currency backend is missing",
                        FILE,
                        raw);
                yield FeeBackendPolicy.ALLOW;
            }
        };
    }

    public ActionChain.ChainLimits chainLimits() {
        return new ActionChain.ChainLimits(maxDelay, maxDelayedSteps);
    }
}
