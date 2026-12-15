package com.uxplima.uxmessentials.servertweaks.application;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.servertweaks.domain.ChatReportPolicy;
import com.uxplima.uxmessentials.servertweaks.domain.ConsoleFilterPolicy;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public record ServerTweaksConfig(
        F3Brand f3Brand, ConsoleFilter consoleFilter, NoChatReports noChatReports, SignedVelocity signedVelocity) {

    public ServerTweaksConfig {
        Objects.requireNonNull(f3Brand, "f3Brand");
        Objects.requireNonNull(consoleFilter, "consoleFilter");
        Objects.requireNonNull(noChatReports, "noChatReports");
        Objects.requireNonNull(signedVelocity, "signedVelocity");
    }

    public static ServerTweaksConfig from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        return new ServerTweaksConfig(
                F3Brand.from(config),
                ConsoleFilter.from(config),
                NoChatReports.from(config),
                SignedVelocity.from(config));
    }

    public record F3Brand(boolean enabled, String brand) {

        public static final String DEFAULT_BRAND = "uxmEssentials";

        public F3Brand {
            Objects.requireNonNull(brand, "brand");
        }

        public static F3Brand from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new F3Brand(
                    config.getBoolean("f3-brand.enabled", true), config.getString("f3-brand.brand", DEFAULT_BRAND));
        }
    }

    public record ConsoleFilter(boolean enabled, List<String> patterns) {

        public ConsoleFilter {
            patterns = List.copyOf(Objects.requireNonNull(patterns, "patterns"));
        }

        public static ConsoleFilter from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new ConsoleFilter(
                    config.getBoolean("console-filter.enabled", false),
                    config.getStringList("console-filter.patterns", List.of()));
        }

        public ConsoleFilterPolicy toPolicy() {
            return new ConsoleFilterPolicy(enabled, patterns);
        }
    }

    public record NoChatReports(boolean enabled) {

        public static NoChatReports from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new NoChatReports(config.getBoolean("no-chat-reports.enabled", false));
        }

        public ChatReportPolicy toPolicy() {
            return new ChatReportPolicy(enabled);
        }
    }

    public record SignedVelocity(boolean enabled) {

        public static SignedVelocity from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new SignedVelocity(config.getBoolean("signed-velocity.enabled", false));
        }
    }
}
