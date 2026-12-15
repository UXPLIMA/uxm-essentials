package com.uxplima.uxmessentials.migration.convert.map;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ImportedUser(
        PlayerRef owner,
        List<Home> homes,
        Optional<BigDecimal> balance,
        List<ImportedMail> mail,
        Map<KitId, Instant> kitClaims) {

    public ImportedUser {
        Objects.requireNonNull(owner, "owner");
        homes = List.copyOf(Objects.requireNonNull(homes, "homes"));
        Objects.requireNonNull(balance, "balance");
        mail = List.copyOf(Objects.requireNonNull(mail, "mail"));
        kitClaims = Map.copyOf(Objects.requireNonNull(kitClaims, "kitClaims"));
    }

    public ImportedUser(PlayerRef owner, List<Home> homes, Optional<BigDecimal> balance, List<ImportedMail> mail) {
        this(owner, homes, balance, mail, Map.of());
    }
}
