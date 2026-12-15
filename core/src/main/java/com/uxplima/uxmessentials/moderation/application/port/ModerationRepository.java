package com.uxplima.uxmessentials.moderation.application.port;

import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.domain.BanEntry;
import com.uxplima.uxmessentials.moderation.domain.IpBan;
import com.uxplima.uxmessentials.moderation.domain.JailEntry;
import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.moderation.domain.ModerationProfile;
import com.uxplima.uxmessentials.moderation.domain.MuteEntry;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.moderation.domain.SeenRecord;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.moderation.domain.Warn;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ModerationRepository {

    ModerationProfile load(PlayerRef target);

    MuteState loadMute(PlayerRef target);

    default Map<UUID, MuteState> loadMutes(Collection<PlayerRef> targets) {
        Map<UUID, MuteState> mutes = new HashMap<>();
        for (PlayerRef target : targets) {
            mutes.put(target.uuid(), loadMute(target));
        }
        return mutes;
    }

    JailState loadJail(PlayerRef target);

    default Map<UUID, JailState> loadJails(Collection<PlayerRef> targets) {
        Map<UUID, JailState> jails = new HashMap<>();
        for (PlayerRef target : targets) {
            jails.put(target.uuid(), loadJail(target));
        }
        return jails;
    }

    TempbanState loadTempban(PlayerRef target);

    default Map<UUID, TempbanState> loadTempbans(Collection<PlayerRef> targets) {
        Map<UUID, TempbanState> bans = new HashMap<>();
        for (PlayerRef target : targets) {
            bans.put(target.uuid(), loadTempban(target));
        }
        return bans;
    }

    List<BanEntry> activeBans(Instant now, int limit);

    List<MuteEntry> activeMutes(Instant now, int limit);

    List<JailEntry> activeJails(Instant now, int limit);

    void saveMute(PlayerRef target, MuteState mute);

    boolean replaceMute(PlayerRef target, MuteState expected, MuteState replacement);

    void saveJail(PlayerRef target, JailState jail);

    void saveTempban(PlayerRef target, TempbanState tempban);

    boolean replaceTempban(PlayerRef target, TempbanState expected, TempbanState.Active replacement);

    int appendWarn(PlayerRef target, Warn warn);

    List<Warn> warns(PlayerRef target, Instant now);

    int clearWarns(PlayerRef target);

    int clearWarnsByActor(PlayerRef target, PlayerRef actor);

    void saveIpBan(IpBan ban);

    Optional<IpBan> loadIpBan(String ip);

    boolean replaceIpBan(Optional<IpBan> expected, IpBan replacement);

    boolean removeIpBan(String ip);

    Optional<IpBan> activeIpBan(String ip, Instant now);

    void recordSeen(PlayerRef who, Optional<String> ip, Instant at);

    default void touchSeen(PlayerRef who, Optional<String> ip, Instant at) {
        if (seen(who).isPresent()) {
            recordSeen(who, ip, at);
        }
    }

    Optional<SeenRecord> seen(PlayerRef who);

    void ensureUserExists(PlayerRef target, Instant at);

    boolean isLockedDown();

    void setLockedDown(boolean enabled);
}
