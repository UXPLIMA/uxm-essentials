package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Locale;
import java.util.Objects;

import com.uxplima.uxmessentials.poses.application.PoseSessions;
import com.uxplima.uxmessentials.poses.application.port.PlayerSitPreferences;
import com.uxplima.uxmessentials.poses.domain.PoseSession;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StorePosesPlaceholders implements PosesPlaceholders {

    private final PoseSessions sessions;
    private final PlayerSitPreferences preferences;

    public StorePosesPlaceholders(PoseSessions sessions, PlayerSitPreferences preferences) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.preferences = Objects.requireNonNull(preferences, "preferences");
    }

    private static final String NONE = "none";

    @Override
    public boolean sitting(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return sessions.current(who)
                .filter(session -> session.type() == PoseType.SIT)
                .isPresent();
    }

    @Override
    public boolean posing(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return sessions.current(who)
                .map(PoseSession::type)
                .filter(type -> type != PoseType.SIT && type != PoseType.PLAYER_SIT)
                .isPresent();
    }

    @Override
    public String pose(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return sessions.current(who)
                .map(PoseSession::type)
                .map(StorePosesPlaceholders::poseName)
                .orElse(NONE);
    }

    private static String poseName(PoseType type) {
        return type == PoseType.PLAYER_SIT ? "sit" : type.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean allowsSitting(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return preferences.allowsSitting(who);
    }
}
