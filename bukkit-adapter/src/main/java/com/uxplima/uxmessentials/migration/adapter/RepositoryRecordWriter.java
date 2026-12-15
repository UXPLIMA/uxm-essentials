package com.uxplima.uxmessentials.migration.adapter;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.kits.adapter.outbound.KitItemCodec;
import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitItem;
import com.uxplima.uxmessentials.migration.AccountNames;
import com.uxplima.uxmessentials.migration.ConflictPolicy;
import com.uxplima.uxmessentials.migration.ImportOptions;
import com.uxplima.uxmessentials.migration.ImportRecord;
import com.uxplima.uxmessentials.migration.PlayerWarpRecordWriter;
import com.uxplima.uxmessentials.migration.RecordOutcome;
import com.uxplima.uxmessentials.migration.RecordResult;
import com.uxplima.uxmessentials.migration.RecordWriter;
import com.uxplima.uxmessentials.migration.UserRecordWriter;
import com.uxplima.uxmessentials.migration.convert.map.ImportedKit;
import com.uxplima.uxmessentials.migration.convert.map.ImportedModeration;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.IpBan;
import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.moderation.domain.ModerationProfile;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.moderation.domain.Warn;
import com.uxplima.uxmessentials.shared.adapter.outbound.IpLiteral;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RepositoryRecordWriter implements RecordWriter {

    private final UserRecordWriter users;
    private final WarpRepository warps;
    private final ModerationRepository moderation;
    private final KitRepository kits;
    private final HologramRepository holograms;
    private final WorldRepository worlds;
    private final PlayerWarpRecordWriter playerWarps;
    private final AccountNames accounts;
    private final Clock clock;
    private final Logger log;

    public RepositoryRecordWriter(
            UserRecordWriter users,
            WarpRepository warps,
            ModerationRepository moderation,
            KitRepository kits,
            HologramRepository holograms,
            WorldRepository worlds,
            PlayerWarpRecordWriter playerWarps,
            AccountNames accounts,
            Clock clock,
            Logger log) {
        this.users = Objects.requireNonNull(users, "users");
        this.warps = Objects.requireNonNull(warps, "warps");
        this.moderation = Objects.requireNonNull(moderation, "moderation");
        this.kits = Objects.requireNonNull(kits, "kits");
        this.holograms = Objects.requireNonNull(holograms, "holograms");
        this.worlds = Objects.requireNonNull(worlds, "worlds");
        this.playerWarps = Objects.requireNonNull(playerWarps, "playerWarps");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public RecordResult write(ImportRecord record, ImportOptions options) {
        Objects.requireNonNull(record, "record");
        Objects.requireNonNull(options, "options");
        return switch (record) {
            case ImportRecord.AccountRecord account ->
                RecordResult.of(accounts.record(account.account()) ? RecordOutcome.WRITTEN : RecordOutcome.SKIPPED);
            case ImportRecord.UserRecord user -> users.write(user.user(), options);
            case ImportRecord.WarpRecord warp ->
                RecordResult.of(writeWarp(warp.warp().warp(), options));
            case ImportRecord.PlayerWarpRecord warp -> RecordResult.of(playerWarps.write(warp.warp()));
            case ImportRecord.KitRecord kit -> RecordResult.of(writeKit(kit.kit(), options));
            case ImportRecord.ModerationRecord rec -> RecordResult.of(writeModeration(rec.moderation(), options));
            case ImportRecord.BanRecord ban -> RecordResult.of(writeBan(ban, options));
            case ImportRecord.IpBanRecord ban -> RecordResult.of(writeIpBan(ban.ban(), options));
            case ImportRecord.WarnRecord warn -> RecordResult.of(writeWarn(warn));
            case ImportRecord.HologramRecord hologram ->
                RecordResult.of(writeHologram(hologram.hologram().hologram(), options));
            case ImportRecord.WorldRecord world ->
                RecordResult.of(writeWorld(world.world().world(), options));
        };
    }

    private RecordOutcome writeWorld(ManagedWorld world, ImportOptions options) {
        boolean existed = worlds.exists(world.name());
        if (existed && options.onConflict() == ConflictPolicy.SKIP) {
            return RecordOutcome.SKIPPED;
        }
        worlds.save(world);
        return existed ? RecordOutcome.OVERWRITTEN : RecordOutcome.WRITTEN;
    }

    private RecordOutcome writeHologram(Hologram hologram, ImportOptions options) {
        HologramName name = hologram.name();
        boolean existed = holograms.exists(name);
        if (existed && options.onConflict() == ConflictPolicy.SKIP) {
            return RecordOutcome.SKIPPED;
        }
        holograms.save(hologram);
        return existed ? RecordOutcome.OVERWRITTEN : RecordOutcome.WRITTEN;
    }

    private RecordOutcome writeWarp(Warp warp, ImportOptions options) {
        WarpName name = warp.name();
        boolean existed = warps.exists(name);
        if (existed && options.onConflict() == ConflictPolicy.SKIP) {
            return RecordOutcome.SKIPPED;
        }
        warps.save(warp);
        return existed ? RecordOutcome.OVERWRITTEN : RecordOutcome.WRITTEN;
    }

    private RecordOutcome writeKit(ImportedKit imported, ImportOptions options) {
        KitDefinition raw = imported.definition();
        boolean existed = kits.exists(raw.id());
        if (existed && options.onConflict() == ConflictPolicy.SKIP) {
            kits.find(raw.id())
                    .filter(kept -> !kept.requiresPermission())
                    .ifPresent(kept -> log.warn(
                            "kit {} was kept as it is and needs no permission; set permission = true in its file to"
                                    + " reserve it",
                            kept.id().value()));
            return RecordOutcome.SKIPPED;
        }
        kits.save(raw.withItems(convertItems(raw.items())));
        return existed ? RecordOutcome.OVERWRITTEN : RecordOutcome.WRITTEN;
    }

    private List<KitItem> convertItems(List<KitItem> rawItems) {
        List<KitItem> converted = new ArrayList<>();
        for (KitItem raw : rawItems) {
            EssentialsXKitItemConverter.toStack(raw.data())
                    .map(KitItemCodec::encode)
                    .ifPresent(converted::add);
        }
        return converted;
    }

    private RecordOutcome writeModeration(ImportedModeration imported, ImportOptions options) {
        ModerationProfile profile = imported.profile();
        PlayerRef target = profile.target();
        boolean existed = isSanctioned(moderation.load(target));
        if (existed && options.onConflict() == ConflictPolicy.SKIP) {
            return RecordOutcome.SKIPPED;
        }
        moderation.ensureUserExists(target, Instant.EPOCH);
        applySanctions(profile);
        return existed ? RecordOutcome.OVERWRITTEN : RecordOutcome.WRITTEN;
    }

    private void applySanctions(ModerationProfile profile) {
        if (!(profile.mute() instanceof MuteState.None)) {
            moderation.saveMute(profile.target(), profile.mute());
        }
        if (!(profile.jail() instanceof JailState.None)) {
            moderation.saveJail(profile.target(), profile.jail());
        }
    }

    private static boolean isSanctioned(ModerationProfile existing) {
        return !(existing.mute() instanceof MuteState.None) || !(existing.jail() instanceof JailState.None);
    }

    private RecordOutcome writeBan(ImportRecord.BanRecord rec, ImportOptions options) {
        PlayerRef target = rec.target();
        boolean existed = moderation.loadTempban(target) instanceof TempbanState.Active;
        if (existed && options.onConflict() == ConflictPolicy.SKIP) {
            return RecordOutcome.SKIPPED;
        }
        moderation.ensureUserExists(target, clock.instant());
        moderation.saveTempban(target, rec.ban());
        return existed ? RecordOutcome.OVERWRITTEN : RecordOutcome.WRITTEN;
    }

    private RecordOutcome writeIpBan(IpBan imported, ImportOptions options) {
        IpBan ban = canonical(imported);
        boolean existed = moderation.activeIpBan(ban.ip(), clock.instant()).isPresent();
        if (existed && options.onConflict() == ConflictPolicy.SKIP) {
            return RecordOutcome.SKIPPED;
        }
        moderation.saveIpBan(ban);
        return existed ? RecordOutcome.OVERWRITTEN : RecordOutcome.WRITTEN;
    }

    static IpBan canonical(IpBan ban) {
        return IpLiteral.canonical(ban.ip())
                .filter(ip -> !ip.equals(ban.ip()))
                .map(ip -> new IpBan(ip, ban.until(), ban.reason(), ban.target(), ban.issuer(), ban.issuedAt()))
                .orElse(ban);
    }

    private RecordOutcome writeWarn(ImportRecord.WarnRecord rec) {
        PlayerRef target = rec.target();
        if (hasEquivalentWarn(target, rec.warn())) {
            return RecordOutcome.SKIPPED;
        }
        moderation.ensureUserExists(target, clock.instant());
        moderation.appendWarn(target, rec.warn());
        return RecordOutcome.WRITTEN;
    }

    private boolean hasEquivalentWarn(PlayerRef target, Warn warn) {
        return moderation.warns(target, warn.issuedAt()).stream().anyMatch(existing -> existing.equals(warn));
    }
}
