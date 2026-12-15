package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record EssXUserdata(
        UUID uuid,
        String name,
        Map<String, EssXLocation> homes,
        Optional<BigDecimal> balance,
        List<EssXMail> mail,
        EssXModeration moderation,
        Map<String, Long> kitTimestamps,
        Optional<Instant> lastSeen) {

    public EssXUserdata {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(name, "name");
        homes = Map.copyOf(Objects.requireNonNull(homes, "homes"));
        Objects.requireNonNull(balance, "balance");
        mail = List.copyOf(Objects.requireNonNull(mail, "mail"));
        Objects.requireNonNull(moderation, "moderation");
        kitTimestamps = Map.copyOf(Objects.requireNonNull(kitTimestamps, "kitTimestamps"));
        Objects.requireNonNull(lastSeen, "lastSeen");
    }

    public EssXUserdata withName(String otherName) {
        return new EssXUserdata(uuid, otherName, homes, balance, mail, moderation, kitTimestamps, lastSeen);
    }
}
