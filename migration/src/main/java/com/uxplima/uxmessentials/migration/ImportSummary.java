package com.uxplima.uxmessentials.migration;

import java.time.Duration;
import java.util.concurrent.atomic.LongAdder;

import com.uxplima.uxmessentials.migration.convert.SourceId;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ImportSummary {

    private final SourceId source;
    private final ImportMode mode;
    private final LongAdder accounts = new LongAdder();
    private final LongAdder users = new LongAdder();
    private final LongAdder warps = new LongAdder();
    private final LongAdder playerWarps = new LongAdder();
    private final LongAdder kits = new LongAdder();
    private final LongAdder jails = new LongAdder();
    private final LongAdder mutes = new LongAdder();
    private final LongAdder bans = new LongAdder();
    private final LongAdder ipBans = new LongAdder();
    private final LongAdder warns = new LongAdder();
    private final LongAdder holograms = new LongAdder();
    private final LongAdder worlds = new LongAdder();
    private final LongAdder skipped = new LongAdder();
    private final LongAdder partial = new LongAdder();
    private final LongAdder failed = new LongAdder();

    public ImportSummary(SourceId source, ImportMode mode) {
        this.source = java.util.Objects.requireNonNull(source, "source");
        this.mode = java.util.Objects.requireNonNull(mode, "mode");
    }

    public void record(ImportRecord rec, RecordOutcome outcome) {
        countKind(rec);
        if (outcome == RecordOutcome.SKIPPED) {
            skipped.increment();
        } else if (outcome == RecordOutcome.FAILED) {
            failed.increment();
        } else if (outcome == RecordOutcome.PARTIAL) {
            partial.increment();
        }
    }

    private void countKind(ImportRecord rec) {
        switch (rec) {
            case ImportRecord.AccountRecord ignored -> accounts.increment();
            case ImportRecord.UserRecord ignored -> users.increment();
            case ImportRecord.WarpRecord ignored -> warps.increment();
            case ImportRecord.PlayerWarpRecord ignored -> playerWarps.increment();
            case ImportRecord.KitRecord ignored -> kits.increment();
            case ImportRecord.ModerationRecord moderation -> countModeration(moderation);
            case ImportRecord.BanRecord ignored -> bans.increment();
            case ImportRecord.IpBanRecord ignored -> ipBans.increment();
            case ImportRecord.WarnRecord ignored -> warns.increment();
            case ImportRecord.HologramRecord ignored -> holograms.increment();
            case ImportRecord.WorldRecord ignored -> worlds.increment();
        }
    }

    private void countModeration(ImportRecord.ModerationRecord rec) {
        if (rec.moderation().hasJail()) {
            jails.increment();
        }
        if (rec.moderation().hasMute()) {
            mutes.increment();
        }
    }

    public SourceId source() {
        return source;
    }

    public boolean dryRun() {
        return mode.isDryRun();
    }

    public long accounts() {
        return accounts.sum();
    }

    public long users() {
        return users.sum();
    }

    public long warps() {
        return warps.sum();
    }

    public long playerWarps() {
        return playerWarps.sum();
    }

    public long kits() {
        return kits.sum();
    }

    public long jails() {
        return jails.sum();
    }

    public long mutes() {
        return mutes.sum();
    }

    public long bans() {
        return bans.sum();
    }

    public long ipBans() {
        return ipBans.sum();
    }

    public long warns() {
        return warns.sum();
    }

    public long holograms() {
        return holograms.sum();
    }

    public long worlds() {
        return worlds.sum();
    }

    public long skipped() {
        return skipped.sum();
    }

    public long partial() {
        return partial.sum();
    }

    public long failed() {
        return failed.sum();
    }

    public long total() {
        return accounts()
                + users()
                + warps()
                + playerWarps()
                + kits()
                + moderation()
                + bans()
                + ipBans()
                + warns()
                + holograms()
                + worlds();
    }

    private long moderation() {
        return Math.max(jails(), mutes());
    }

    public String describe(Duration elapsed) {
        return "source=" + source + " dry_run=" + dryRun() + " accounts=" + accounts() + " users=" + users() + " warps="
                + warps()
                + " player_warps=" + playerWarps() + " kits=" + kits() + " jails=" + jails() + " mutes=" + mutes()
                + " bans=" + bans() + " ip_bans=" + ipBans() + " warns=" + warns() + " holograms=" + holograms()
                + " worlds=" + worlds() + " skipped=" + skipped() + " partial=" + partial() + " failed=" + failed()
                + " duration_ms="
                + elapsed.toMillis();
    }
}
