package com.uxplima.uxmessentials.moderation.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ModerationAudit {

    void muted(PlayerRef actor, PlayerRef target, Optional<String> duration, boolean ok, Optional<String> reason);

    void unmuted(PlayerRef actor, PlayerRef target, boolean ok, Optional<String> reason);

    void jailed(
            PlayerRef actor,
            PlayerRef target,
            String jail,
            Optional<String> duration,
            boolean ok,
            Optional<String> reason);

    void unjailed(PlayerRef actor, PlayerRef target, boolean ok, Optional<String> reason);

    void tempbanned(PlayerRef actor, PlayerRef target, String duration, boolean ok, Optional<String> reason);

    void unbanned(PlayerRef actor, PlayerRef target, boolean ok);

    void warned(PlayerRef actor, PlayerRef target, boolean ok, Optional<String> reason);

    void clearedWarns(PlayerRef actor, PlayerRef target, boolean ok, int count);

    void kicked(PlayerRef actor, PlayerRef target, boolean ok, Optional<String> reason);

    void kickedAll(PlayerRef actor, int affected, Optional<String> reason);

    void froze(PlayerRef actor, PlayerRef target, boolean frozen, boolean ok);

    void ipBanned(
            PlayerRef actor,
            String targetIp,
            Optional<UUID> target,
            Optional<String> duration,
            boolean ok,
            Optional<String> reason);

    void ipUnbanned(PlayerRef actor, String targetIp, boolean ok);

    void altDetected(UUID uuid, String ip, List<UUID> matchedAlts, boolean kicked);

    void jailLocationDefined(PlayerRef actor, String jail);

    void jailLocationRemoved(PlayerRef actor, String jail);

    void lockdown(UUID actor, boolean enabled);
}
