package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface KitsPlaceholders {

    Optional<Duration> cooldownRemaining(PlayerRef who, String kitId);

    Optional<Boolean> available(PlayerRef who, String kitId);

    Optional<Boolean> hasPermission(PlayerRef who, String kitId);

    Optional<BigDecimal> cost(String kitId);

    Optional<Integer> claimsLeft(PlayerRef who, String kitId);

    List<String> usableIds(PlayerRef who);
}
