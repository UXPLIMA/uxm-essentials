package com.uxplima.uxmessentials.moderation.adapter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.uxplima.uxmessentials.moderation.application.CaseVariantSanctions;
import com.uxplima.uxmessentials.moderation.domain.AddressStrictness;
import com.uxplima.uxmessentials.moderation.domain.PunishmentTemplate;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.moderation.domain.WarnEscalation;
import com.uxplima.uxmessentials.moderation.domain.WarnEscalation.EscalationAction;
import com.uxplima.uxmessentials.moderation.domain.WarnEscalation.EscalationStep;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationSettings {

    private static final List<String> DEFAULT_BLOCKED_COMMANDS =
            List.of("me", "msg", "tell", "w", "whisper", "teammsg", "tm", "mail", "helpop", "r", "reply");

    private static final List<String> DEFAULT_ESCALATION = List.of("3:tempmute:1h", "5:tempban:1d");

    private final ConfigStore config;
    private final List<String> jails;
    private final Optional<String> defaultJail;
    private final boolean wallClockDefault;
    private final Set<String> mutedBlockedCommands;
    private final Set<String> mutedAllowedCommands;
    private final WarnEscalation warnEscalation;
    private final boolean silentByDefault;
    private final AddressStrictness addressStrictness;
    private final boolean censorIpAddresses;
    private final boolean refuseNameCaseVariants;
    private final CaseVariantSanctions.Reach caseVariantSanctions;
    private final List<String> caseVariantAddressIgnore;
    private final int caseVariantAddressBusyAfter;
    private final Map<String, PunishmentTemplate> templates;
    private final boolean discordNotify;

    public ModerationSettings(ConfigStore config, Logger log) {
        this.config = Objects.requireNonNull(config, "config");
        Objects.requireNonNull(log, "log");
        this.jails = config.getStringList("jails", List.of()).stream()
                .map(name -> name.toLowerCase(Locale.ROOT))
                .toList();
        this.defaultJail = Optional.of(config.getString("default-jail", "").strip())
                .filter(name -> !name.isEmpty())
                .map(name -> name.toLowerCase(Locale.ROOT));
        this.wallClockDefault = "wall-clock".equalsIgnoreCase(config.getString("jail-countdown", "online-only"));
        this.mutedBlockedCommands = config.getStringList("muted-blocked-commands", DEFAULT_BLOCKED_COMMANDS).stream()
                .map(name -> name.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
        this.mutedAllowedCommands = config.getStringList("muted-allowed-commands", List.of()).stream()
                .map(name -> name.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
        this.warnEscalation = parseEscalation(config.getStringList("warnings.actions", DEFAULT_ESCALATION), log);
        this.silentByDefault = config.getBoolean("broadcast.silent-by-default", false);
        this.addressStrictness = AddressStrictness.parse(config.getString("address-strictness", "NORMAL"));
        this.censorIpAddresses = config.getBoolean("censor-ip-addresses", false);
        this.refuseNameCaseVariants = config.getBoolean("refuse-name-case-variants", false);
        this.caseVariantSanctions =
                CaseVariantSanctions.Reach.parse(config.getString("case-variant-sanctions", "newer-or-address"), log);
        this.caseVariantAddressIgnore = List.copyOf(config.getStringList("case-variant-address.ignore", List.of()));
        this.caseVariantAddressBusyAfter = Math.max(1, config.getInt("case-variant-address.busy-after", 3));
        this.templates = parseTemplates(config, log);
        this.discordNotify = config.getBoolean("discord-notify", false);
    }

    public Set<String> mutedBlockedCommands() {
        return mutedBlockedCommands;
    }

    public Set<String> mutedAllowedCommands() {
        return mutedAllowedCommands;
    }

    public WarnEscalation warnEscalation() {
        return warnEscalation;
    }

    public boolean silentByDefault() {
        return silentByDefault;
    }

    public java.time.Duration freezeNoticeInterval() {
        return java.time.Duration.ofSeconds(Math.max(0, config.getInt("freeze.notice-interval-seconds", 3)));
    }

    public AddressStrictness addressStrictness() {
        return addressStrictness;
    }

    public boolean censorIpAddresses() {
        return censorIpAddresses;
    }

    public boolean refuseNameCaseVariants() {
        return refuseNameCaseVariants;
    }

    public CaseVariantSanctions.Reach caseVariantSanctions() {
        return caseVariantSanctions;
    }

    public List<String> caseVariantAddressIgnore() {
        return caseVariantAddressIgnore;
    }

    public int caseVariantAddressBusyAfter() {
        return caseVariantAddressBusyAfter;
    }

    public Map<String, PunishmentTemplate> templates() {
        return templates;
    }

    public boolean discordNotify() {
        return discordNotify;
    }

    private static Map<String, PunishmentTemplate> parseTemplates(ConfigStore config, Logger log) {
        Map<String, PunishmentTemplate> parsed = new LinkedHashMap<>();
        for (String name : config.getKeys("templates")) {
            parseTemplate(config, name, log).ifPresent(template -> parsed.put(name, template));
        }
        return Map.copyOf(parsed);
    }

    private static Optional<PunishmentTemplate> parseTemplate(ConfigStore config, String name, Logger log) {
        String reason = config.getString("templates." + name + ".reason", "").trim();
        if (reason.isBlank()) {
            log.warn("Ignoring punishment template '{}' (missing a reason)", name);
            return Optional.empty();
        }
        String rawDuration =
                config.getString("templates." + name + ".duration", "").trim();
        SanctionDuration.Parsed duration = SanctionDuration.parse(rawDuration);
        if (duration.malformed()) {
            log.warn("Ignoring punishment template '{}' (invalid duration '{}')", name, rawDuration);
            return Optional.empty();
        }
        return Optional.of(new PunishmentTemplate(name, reason, duration.duration()));
    }

    private static WarnEscalation parseEscalation(List<String> raw, Logger log) {
        List<EscalationStep> steps = new ArrayList<>();
        for (String entry : raw) {
            parseStep(entry, log).ifPresent(steps::add);
        }
        return steps.isEmpty() ? WarnEscalation.NONE : new WarnEscalation(steps);
    }

    private static Optional<EscalationStep> parseStep(String entry, Logger log) {
        String[] parts = entry.split(":", 3);
        if (parts.length < 2) {
            log.warn("Ignoring malformed warn-escalation rung '{}' (expected count:action[:duration])", entry);
            return Optional.empty();
        }
        Optional<Integer> count = parseCount(parts[0]);
        Optional<EscalationAction> action = parseAction(parts[1]);
        if (count.isEmpty() || action.isEmpty()) {
            log.warn("Ignoring warn-escalation rung '{}' (bad count or action)", entry);
            return Optional.empty();
        }
        boolean timed = action.get() == EscalationAction.TEMPMUTE || action.get() == EscalationAction.TEMPBAN;
        Optional<Duration> duration = parseDuration(parts.length == 3 ? parts[2] : "");
        if (timed && duration.isEmpty()) {
            log.warn("Ignoring warn-escalation rung '{}' ({} needs a duration)", entry, parts[1]);
            return Optional.empty();
        }
        return Optional.of(new EscalationStep(count.get(), action.get(), timed ? duration : Optional.empty()));
    }

    private static Optional<Integer> parseCount(String raw) {
        try {
            int count = Integer.parseInt(raw.trim());
            return count >= 1 ? Optional.of(count) : Optional.empty();
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }

    private static Optional<EscalationAction> parseAction(String raw) {
        try {
            return Optional.of(EscalationAction.valueOf(raw.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknownAction) {
            return Optional.empty();
        }
    }

    private static Optional<Duration> parseDuration(String raw) {
        if (raw.isBlank()) {
            return Optional.empty();
        }
        return SanctionDuration.parse(raw.trim()).duration();
    }

    public List<String> jailNames() {
        return jails;
    }

    public Optional<String> defaultJail() {
        return defaultJail;
    }

    public boolean hasJail(String jail) {
        return jails.contains(jail.toLowerCase(Locale.ROOT));
    }

    public boolean isWallClock(String jail) {
        String key = jail.toLowerCase(Locale.ROOT);
        String mode = config.getString("jail." + key + ".countdown", wallClockDefault ? "wall-clock" : "online-only");
        return "wall-clock".equalsIgnoreCase(mode);
    }

    public Optional<JailLocation> location(String jail) {
        String key = jail.toLowerCase(Locale.ROOT);
        String world = config.getString("jail." + key + ".world", "");
        if (world.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new JailLocation(
                world,
                config.getDouble("jail." + key + ".x", 0.0),
                config.getDouble("jail." + key + ".y", 64.0),
                config.getDouble("jail." + key + ".z", 0.0)));
    }

    public record JailLocation(String world, double x, double y, double z) {

        public JailLocation {
            Objects.requireNonNull(world, "world");
        }
    }
}
