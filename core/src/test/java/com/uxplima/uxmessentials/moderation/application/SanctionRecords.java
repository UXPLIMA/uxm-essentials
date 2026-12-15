package com.uxplima.uxmessentials.moderation.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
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
import org.jspecify.annotations.Nullable;

final class SanctionRecords implements ModerationRepository {

    private final Map<UUID, List<Warn>> warns = new HashMap<>();
    private final Map<UUID, MuteState> mutes = new HashMap<>();
    private final Map<UUID, TempbanState> tempbans = new HashMap<>();
    private final Map<String, IpBan> ipBans = new HashMap<>();
    private final List<UUID> seen = new ArrayList<>();
    private boolean lockedDown;
    private boolean unreachable;
    private @Nullable Runnable racingWrite;
    private boolean losingEveryRace;
    private int failingMuteReads;
    private int muteReads;
    private @Nullable Runnable duringMuteRead;

    List<Warn> allWarns(PlayerRef target) {
        return List.copyOf(warns.getOrDefault(target.uuid(), List.of()));
    }

    void failMuteReads(int times) {
        failingMuteReads = times;
    }

    int muteReads() {
        return muteReads;
    }

    void duringNextMuteRead(Runnable meanwhile) {
        duringMuteRead = meanwhile;
    }

    void goUnreachable() {
        unreachable = true;
    }

    private void reach() {
        if (unreachable) {
            throw new IllegalStateException("the database is unreachable");
        }
    }

    List<UUID> seen() {
        return List.copyOf(seen);
    }

    @Override
    public int appendWarn(PlayerRef target, Warn warn) {
        warns.computeIfAbsent(target.uuid(), key -> new ArrayList<>()).add(warn);
        return warns(target, warn.issuedAt()).size();
    }

    @Override
    public List<Warn> warns(PlayerRef target, Instant now) {
        return warns.getOrDefault(target.uuid(), List.of()).stream()
                .filter(warn -> !warn.isExpiredAt(now))
                .toList();
    }

    @Override
    public int clearWarns(PlayerRef target) {
        List<Warn> removed = warns.remove(target.uuid());
        return removed == null ? 0 : removed.size();
    }

    @Override
    public int clearWarnsByActor(PlayerRef target, PlayerRef actor) {
        List<Warn> rows = warns.getOrDefault(target.uuid(), new ArrayList<>());
        int before = rows.size();
        rows.removeIf(warn -> warn.issuer().uuid().equals(Optional.of(actor.uuid())));
        return before - rows.size();
    }

    @Override
    public MuteState loadMute(PlayerRef target) {
        muteReads++;
        if (failingMuteReads > 0) {
            failingMuteReads--;
            throw new IllegalStateException("the database is unreachable");
        }
        MuteState read = mutes.getOrDefault(target.uuid(), MuteState.none());
        Runnable meanwhile = duringMuteRead;
        duringMuteRead = null;
        if (meanwhile != null) {
            meanwhile.run();
        }
        return read;
    }

    @Override
    public void saveMute(PlayerRef target, MuteState mute) {
        mutes.put(target.uuid(), mute);
    }

    @Override
    public TempbanState loadTempban(PlayerRef target) {
        reach();
        return tempbans.getOrDefault(target.uuid(), TempbanState.none());
    }

    @Override
    public void saveTempban(PlayerRef target, TempbanState tempban) {
        tempbans.put(target.uuid(), tempban);
    }

    void beforeNextReplace(Runnable write) {
        racingWrite = write;
    }

    void loseEveryReplace() {
        losingEveryRace = true;
    }

    private boolean landsOn(Supplier<Object> current, Object expected) {
        Runnable racing = racingWrite;
        racingWrite = null;
        if (racing != null) {
            racing.run();
        }
        return !losingEveryRace && current.get().equals(expected);
    }

    @Override
    public boolean replaceTempban(PlayerRef target, TempbanState expected, TempbanState.Active replacement) {
        if (!landsOn(() -> loadTempban(target), expected)) {
            return false;
        }
        tempbans.put(target.uuid(), replacement);
        return true;
    }

    @Override
    public boolean replaceMute(PlayerRef target, MuteState expected, MuteState replacement) {
        if (!landsOn(() -> loadMute(target), expected)) {
            return false;
        }
        mutes.put(target.uuid(), replacement);
        return true;
    }

    @Override
    public Optional<IpBan> loadIpBan(String ip) {
        return Optional.ofNullable(ipBans.get(ip));
    }

    @Override
    public boolean replaceIpBan(Optional<IpBan> expected, IpBan replacement) {
        if (!landsOn(() -> loadIpBan(replacement.ip()), expected)) {
            return false;
        }
        ipBans.put(replacement.ip(), replacement);
        return true;
    }

    @Override
    public void saveIpBan(IpBan ban) {
        ipBans.put(ban.ip(), ban);
    }

    @Override
    public boolean removeIpBan(String ip) {
        return ipBans.remove(ip) != null;
    }

    @Override
    public Optional<IpBan> activeIpBan(String ip, Instant now) {
        reach();
        return Optional.ofNullable(ipBans.get(ip)).filter(ban -> ban.isActiveAt(now));
    }

    @Override
    public void recordSeen(PlayerRef who, Optional<String> ip, Instant at) {
        seen.add(who.uuid());
    }

    @Override
    public Optional<SeenRecord> seen(PlayerRef who) {
        return Optional.empty();
    }

    @Override
    public void ensureUserExists(PlayerRef target, Instant at) {}

    @Override
    public boolean isLockedDown() {
        reach();
        return lockedDown;
    }

    @Override
    public void setLockedDown(boolean enabled) {
        lockedDown = enabled;
    }

    @Override
    public ModerationProfile load(PlayerRef target) {
        return new ModerationProfile(target, loadMute(target), JailState.none(), loadTempban(target));
    }

    @Override
    public JailState loadJail(PlayerRef target) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void saveJail(PlayerRef target, JailState jail) {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<BanEntry> activeBans(Instant now, int limit) {
        List<BanEntry> active = new ArrayList<>();
        tempbans.forEach((target, state) -> {
            if (state instanceof TempbanState.Active ban && ban.isActiveAt(now)) {
                active.add(new BanEntry(target, ban.issuer(), ban.reason(), ban.until(), ban.issuedAt()));
            }
        });
        return active.stream().limit(limit).toList();
    }

    @Override
    public List<MuteEntry> activeMutes(Instant now, int limit) {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<JailEntry> activeJails(Instant now, int limit) {
        throw new UnsupportedOperationException();
    }
}
