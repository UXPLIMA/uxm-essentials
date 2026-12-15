package com.uxplima.uxmessentials.playerstate.application.port;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import com.uxplima.uxmessentials.playerstate.domain.PlaytimeSummary;

public interface PlaytimeRepository {

    void addSeconds(UUID uuid, LocalDate day, long activeDelta, long afkDelta);

    PlaytimeSummary summaryOf(UUID uuid, LocalDate today);

    void adjust(UUID uuid, long deltaSeconds);

    Map<UUID, Long> activeTotals();

    boolean imported(UUID uuid);

    void markImported(UUID uuid);

    void reset(UUID uuid);

    void resetAll();
}
