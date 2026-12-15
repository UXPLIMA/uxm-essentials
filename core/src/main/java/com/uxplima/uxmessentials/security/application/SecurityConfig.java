package com.uxplima.uxmessentials.security.application;

import java.time.Duration;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import com.uxplima.uxmessentials.security.domain.AltLimitPolicy;
import com.uxplima.uxmessentials.security.domain.ClientIdMode;
import com.uxplima.uxmessentials.security.domain.ClientPolicy;
import com.uxplima.uxmessentials.security.domain.FreezeRestriction;
import com.uxplima.uxmessentials.security.domain.LockoutPolicy;
import com.uxplima.uxmessentials.security.domain.OperatorList;
import com.uxplima.uxmessentials.security.domain.PinPolicy;
import com.uxplima.uxmessentials.security.domain.ReauthPolicy;
import com.uxplima.uxmessentials.security.domain.RevokedAccess;
import com.uxplima.uxmessentials.security.domain.SafetyNet;
import com.uxplima.uxmessentials.security.domain.SpectatorPolicy;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;

public record SecurityConfig(
        boolean enabled,
        TwoFactorSettings twoFactor,
        JoinVerification joinVerification,
        OpProtection opProtection,
        IpGuard ipGuard,
        ClientId clientId,
        Feedback feedback,
        AllowedOperators allowedOperators) {

    public SecurityConfig {
        Objects.requireNonNull(twoFactor, "twoFactor");
        Objects.requireNonNull(joinVerification, "joinVerification");
        Objects.requireNonNull(opProtection, "opProtection");
        Objects.requireNonNull(ipGuard, "ipGuard");
        Objects.requireNonNull(clientId, "clientId");
        Objects.requireNonNull(feedback, "feedback");
        Objects.requireNonNull(allowedOperators, "allowedOperators");
    }

    private static final AtomicBoolean TOLD_SHIPPED_REASON = new AtomicBoolean();

    public static SecurityConfig from(ConfigStore config, Logger log) {
        return from(config, log, TOLD_SHIPPED_REASON);
    }

    static SecurityConfig from(ConfigStore config, Logger log, AtomicBoolean told) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(told, "told");
        SecurityConfig read = from(config);
        boolean bansInUse = read.enabled()
                && read.joinVerification().enabled()
                && read.joinVerification().lockoutBans();
        if (bansInUse && JoinVerification.holdsShippedReason(config) && told.compareAndSet(false, true)) {
            log.info("modules/security/config.conf still holds the shipped English lockout-ban-reason; recording the"
                    + " @security.verify.lockout-ban-reason line from the message files instead, in the locked-out"
                    + " player's language. Write your own reason there to keep one of your own.");
        }
        return read;
    }

    public static SecurityConfig from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        return new SecurityConfig(
                config.getBoolean("enabled", true),
                TwoFactorSettings.from(config),
                JoinVerification.from(config),
                OpProtection.from(config),
                IpGuard.from(config),
                ClientId.from(config),
                Feedback.from(config),
                AllowedOperators.from(config));
    }

    public record TwoFactorSettings(
            boolean enabled, boolean totp, boolean pin, String issuer, int codeWindow, PinPolicy pinPolicy) {

        private static final String DEFAULT_ISSUER = "uxmEssentials";

        private static final int DEFAULT_WINDOW = 1;

        private static final int DEFAULT_PIN_MIN = 6;
        private static final int DEFAULT_PIN_MAX = 8;

        private static final List<String> DEFAULT_BLOCKED_PINS = List.of(
                "0000", "1111", "2222", "3333", "4444", "5555", "6666", "7777", "8888", "9999", "1234", "4321", "12345",
                "123456", "654321", "1212", "2580", "0852", "1122", "2000", "1990", "2024", "2025");

        private static final int MAX_WINDOW = 5;

        public TwoFactorSettings {
            Objects.requireNonNull(issuer, "issuer");
            Objects.requireNonNull(pinPolicy, "pinPolicy");
            if (issuer.isBlank()) {
                throw new IllegalArgumentException("two-factor issuer must not be blank");
            }
            if (codeWindow < 0 || codeWindow > MAX_WINDOW) {
                throw new IllegalArgumentException("two-factor code-window must be between 0 and " + MAX_WINDOW);
            }
        }

        public static TwoFactorSettings from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            int min = Math.max(1, config.getInt("two-factor.pin-min-length", DEFAULT_PIN_MIN));
            int max = Math.max(min, config.getInt("two-factor.pin-max-length", DEFAULT_PIN_MAX));
            Set<String> blocked = Set.copyOf(config.getStringList("two-factor.blocked-pins", DEFAULT_BLOCKED_PINS));
            return new TwoFactorSettings(
                    config.getBoolean("two-factor.enabled", true),
                    config.getBoolean("two-factor.totp", true),
                    config.getBoolean("two-factor.pin", true),
                    config.getString("two-factor.issuer", DEFAULT_ISSUER),
                    Math.min(MAX_WINDOW, Math.max(0, config.getInt("two-factor.code-window", DEFAULT_WINDOW))),
                    new PinPolicy(min, max, blocked));
        }
    }

    public record JoinVerification(
            boolean enabled,
            boolean trustDevices,
            Duration trustDuration,
            int maxAttempts,
            Duration lockout,
            Set<FreezeRestriction> restrictions,
            SpectatorPolicy spectator,
            SafetyNet safetyNet,
            Duration entryTimeout,
            boolean lockoutBans,
            String lockoutBanReason,
            String holdingArea,
            String transferTo,
            boolean waitForLoginPlugin,
            RevokedAccess revokedAccess,
            Duration switchGrace) {

        private static final int DEFAULT_TRUST_HOURS = 24;
        private static final int DEFAULT_MAX_ATTEMPTS = 3;
        private static final int DEFAULT_LOCKOUT_SECONDS = 300;
        private static final int DEFAULT_ENTRY_TIMEOUT_SECONDS = 60;
        private static final int DEFAULT_SWITCH_GRACE_SECONDS = 30;
        private static final String DEFAULT_LOCKOUT_REASON = "@security.verify.lockout-ban-reason";
        private static final String LOCKOUT_REASON_PATH = "join-verification.lockout-ban-reason";

        private static final String SHIPPED_LOCKOUT_REASON = "Too many failed verification attempts";

        public JoinVerification {
            Objects.requireNonNull(trustDuration, "trustDuration");
            Objects.requireNonNull(lockout, "lockout");
            Objects.requireNonNull(restrictions, "restrictions");
            Objects.requireNonNull(spectator, "spectator");
            Objects.requireNonNull(safetyNet, "safetyNet");
            Objects.requireNonNull(entryTimeout, "entryTimeout");
            Objects.requireNonNull(lockoutBanReason, "lockoutBanReason");
            Objects.requireNonNull(holdingArea, "holdingArea");
            Objects.requireNonNull(transferTo, "transferTo");
            Objects.requireNonNull(revokedAccess, "revokedAccess");
            Objects.requireNonNull(switchGrace, "switchGrace");
            if (switchGrace.isNegative()) {
                throw new IllegalArgumentException("join-verification switch-grace must not be negative");
            }
            if (entryTimeout.isNegative()) {
                throw new IllegalArgumentException("join-verification entry-timeout must not be negative");
            }
            if (maxAttempts < 1) {
                throw new IllegalArgumentException("join-verification max-attempts must be at least 1: " + maxAttempts);
            }
            if (trustDuration.isNegative()) {
                throw new IllegalArgumentException("join-verification trust-duration must not be negative");
            }
            if (lockout.isNegative()) {
                throw new IllegalArgumentException("join-verification lockout must not be negative");
            }
            restrictions =
                    restrictions.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(restrictions));
        }

        public static JoinVerification from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            int trustHours = Math.max(0, config.getInt("join-verification.trust-duration-hours", DEFAULT_TRUST_HOURS));
            int maxAttempts = Math.max(1, config.getInt("join-verification.max-attempts", DEFAULT_MAX_ATTEMPTS));
            int lockoutSeconds =
                    Math.max(0, config.getInt("join-verification.lockout-seconds", DEFAULT_LOCKOUT_SECONDS));
            return new JoinVerification(
                    config.getBoolean("join-verification.enabled", true),
                    config.getBoolean("join-verification.trust-devices", true),
                    Duration.ofHours(trustHours),
                    maxAttempts,
                    Duration.ofSeconds(lockoutSeconds),
                    restrictionsFrom(config),
                    SpectatorPolicy.parse(config.getString("join-verification.spectator-mode", "adventure")),
                    SafetyNet.parse(config.getString("join-verification.safety-net", "kick")),
                    Duration.ofSeconds(Math.max(
                            0,
                            config.getInt("join-verification.entry-timeout-seconds", DEFAULT_ENTRY_TIMEOUT_SECONDS))),
                    config.getBoolean("join-verification.lockout-bans", true),
                    holdsShippedReason(config)
                            ? DEFAULT_LOCKOUT_REASON
                            : config.getString(LOCKOUT_REASON_PATH, DEFAULT_LOCKOUT_REASON),
                    config.getString("join-verification.holding-area", ""),
                    config.getString("join-verification.transfer-to", ""),
                    config.getBoolean("join-verification.wait-for-login-plugin", true),
                    RevokedAccess.parse(config.getString("join-verification.on-access-revoked", "reverify")),
                    Duration.ofSeconds(Math.max(
                            0, config.getInt("join-verification.switch-grace-seconds", DEFAULT_SWITCH_GRACE_SECONDS))));
        }

        static boolean holdsShippedReason(ConfigStore config) {
            return config.getString(LOCKOUT_REASON_PATH, DEFAULT_LOCKOUT_REASON).equals(SHIPPED_LOCKOUT_REASON);
        }

        public boolean hasEntryTimeout() {
            return !entryTimeout.isZero();
        }

        public boolean hasHoldingArea() {
            return !holdingArea.isBlank();
        }

        public boolean hasTransferTarget() {
            return !transferTo.isBlank();
        }

        public boolean restricts(FreezeRestriction restriction) {
            return restrictions.contains(Objects.requireNonNull(restriction, "restriction"));
        }

        private static Set<FreezeRestriction> restrictionsFrom(ConfigStore config) {
            EnumSet<FreezeRestriction> on = EnumSet.noneOf(FreezeRestriction.class);
            for (FreezeRestriction restriction : FreezeRestriction.values()) {
                if (config.getBoolean("join-verification.restrictions." + restriction.configKey(), true)) {
                    on.add(restriction);
                }
            }
            return on;
        }

        public LockoutPolicy lockoutPolicy() {
            return new LockoutPolicy(maxAttempts);
        }
    }

    public record OpProtection(boolean enabled, List<String> protectedCommands, Duration reauthWindow) {

        private static final int DEFAULT_WINDOW_SECONDS = 60;

        private static final List<String> DEFAULT_COMMANDS = List.of(
                "op", "deop", "stop", "restart", "reload", "gamemode", "ban", "ban-ip", "pardon", "kick", "whitelist");

        public OpProtection {
            Objects.requireNonNull(protectedCommands, "protectedCommands");
            Objects.requireNonNull(reauthWindow, "reauthWindow");
            if (reauthWindow.isNegative()) {
                throw new IllegalArgumentException("op-protection reauth-window must not be negative: " + reauthWindow);
            }
            protectedCommands = List.copyOf(protectedCommands);
        }

        public static OpProtection from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            int windowSeconds =
                    Math.max(0, config.getInt("op-protection.reauth-window-seconds", DEFAULT_WINDOW_SECONDS));
            return new OpProtection(
                    config.getBoolean("op-protection.enabled", true),
                    config.getStringList("op-protection.protected-commands", DEFAULT_COMMANDS),
                    Duration.ofSeconds(windowSeconds));
        }

        public ReauthPolicy policy() {
            return new ReauthPolicy(Set.copyOf(protectedCommands), reauthWindow);
        }
    }

    public record AllowedOperators(boolean enabled, List<String> players) {

        public AllowedOperators {
            players = List.copyOf(Objects.requireNonNull(players, "players"));
        }

        public static AllowedOperators from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new AllowedOperators(
                    config.getBoolean("allowed-operators.enabled", false),
                    config.getStringList("allowed-operators.players", List.of()));
        }

        public OperatorList list() {
            return OperatorList.of(enabled, players);
        }
    }

    public record IpGuard(boolean enabled, int maxAccountsPerIp, boolean notifyStaff) {

        private static final int DEFAULT_MAX_ACCOUNTS = 0;

        public static IpGuard from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new IpGuard(
                    config.getBoolean("ip-guard.enabled", true),
                    Math.max(0, config.getInt("ip-guard.max-accounts-per-ip", DEFAULT_MAX_ACCOUNTS)),
                    config.getBoolean("ip-guard.notify-staff", true));
        }

        public AltLimitPolicy limitPolicy() {
            return new AltLimitPolicy(maxAccountsPerIp);
        }
    }

    public record Feedback(
            boolean titles, String promptSound, String keySound, String successSound, String failureSound) {

        private static final String DEFAULT_PROMPT = "block.note_block.pling";
        private static final String DEFAULT_KEY = "ui.button.click";
        private static final String DEFAULT_SUCCESS = "entity.player.levelup";
        private static final String DEFAULT_FAILURE = "entity.villager.no";

        public Feedback {
            Objects.requireNonNull(promptSound, "promptSound");
            Objects.requireNonNull(keySound, "keySound");
            Objects.requireNonNull(successSound, "successSound");
            Objects.requireNonNull(failureSound, "failureSound");
        }

        public static Feedback from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new Feedback(
                    config.getBoolean("feedback.titles", true),
                    config.getString("feedback.sounds.prompt", DEFAULT_PROMPT),
                    config.getString("feedback.sounds.key", DEFAULT_KEY),
                    config.getString("feedback.sounds.success", DEFAULT_SUCCESS),
                    config.getString("feedback.sounds.failure", DEFAULT_FAILURE));
        }
    }

    public record ClientId(boolean enabled, ClientIdMode mode, List<String> brands) {

        public ClientId {
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(brands, "brands");
            brands = List.copyOf(brands);
        }

        public static ClientId from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new ClientId(
                    config.getBoolean("client-id.enabled", true),
                    parseMode(config.getString("client-id.mode", "flag")),
                    config.getStringList("client-id.brands", List.of()));
        }

        public ClientPolicy policy() {
            return new ClientPolicy(mode, Set.copyOf(brands));
        }

        private static ClientIdMode parseMode(String raw) {
            return switch (raw.strip().toLowerCase(Locale.ROOT)) {
                case "block-list", "blocklist", "block" -> ClientIdMode.BLOCK_LIST;
                case "allow-list", "allowlist", "allow", "whitelist" -> ClientIdMode.ALLOW_LIST;
                default -> ClientIdMode.FLAG;
            };
        }
    }
}
