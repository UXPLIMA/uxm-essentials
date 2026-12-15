package com.uxplima.uxmessentials.moderation.domain;

import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public record DrawnReason(ModerationMessageKey line, Map<String, String> args) {

    private static final Set<ModerationMessageKey> LINES = EnumSet.of(
            ModerationMessageKey.MOD_WARN_ESCALATION_REASON,
            ModerationMessageKey.MOD_WARN_ESCALATION_REASON_BARE,
            ModerationMessageKey.MOD_CASE_VARIANT_REASON,
            ModerationMessageKey.MOD_CASE_VARIANT_REASON_BARE);

    public DrawnReason {
        Objects.requireNonNull(line, "line");
        if (!LINES.contains(line)) {
            throw new IllegalArgumentException("not a reason line: " + line.key());
        }
        args = Map.copyOf(args);
    }

    public static DrawnReason warnStep(int count, Optional<String> warnReason) {
        Objects.requireNonNull(warnReason, "warnReason");
        String total = Integer.toString(count);
        return warnReason
                .filter(text -> !text.isBlank())
                .map(text -> new DrawnReason(
                        ModerationMessageKey.MOD_WARN_ESCALATION_REASON, Map.of("count", total, "reason", text)))
                .orElseGet(() ->
                        new DrawnReason(ModerationMessageKey.MOD_WARN_ESCALATION_REASON_BARE, Map.of("count", total)));
    }

    public static DrawnReason inherited(String from, Optional<String> reason) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(reason, "reason");
        return reason.filter(text -> !text.isBlank())
                .map(text -> new DrawnReason(
                        ModerationMessageKey.MOD_CASE_VARIANT_REASON, Map.of("player", from, "reason", text)))
                .orElseGet(() ->
                        new DrawnReason(ModerationMessageKey.MOD_CASE_VARIANT_REASON_BARE, Map.of("player", from)));
    }

    public static Optional<DrawnReason> stored(String key, Map<String, String> args) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(args, "args");
        return LINES.stream()
                .filter(line -> line.key().equals(key))
                .findFirst()
                .map(line -> new DrawnReason(line, args));
    }

    public String key() {
        return line.key();
    }
}
