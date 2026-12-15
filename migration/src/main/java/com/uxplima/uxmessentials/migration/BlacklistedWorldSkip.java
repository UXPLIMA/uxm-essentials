package com.uxplima.uxmessentials.migration;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.domain.WorldBlacklist;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BlacklistedWorldSkip implements RecordWriter {

    private final RecordWriter delegate;
    private final Supplier<WorldBlacklist> warps;
    private final Supplier<WorldBlacklist> playerWarps;

    public BlacklistedWorldSkip(
            RecordWriter delegate, Supplier<WorldBlacklist> warps, Supplier<WorldBlacklist> playerWarps) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.warps = Objects.requireNonNull(warps, "warps");
        this.playerWarps = Objects.requireNonNull(playerWarps, "playerWarps");
    }

    @Override
    public RecordResult write(ImportRecord record, ImportOptions options) {
        Objects.requireNonNull(record, "record");
        Objects.requireNonNull(options, "options");
        Optional<WorldRef> barred =
                switch (record) {
                    case ImportRecord.WarpRecord warp ->
                        barred(warps, warp.warp().warp().location().world());
                    case ImportRecord.PlayerWarpRecord warp ->
                        barred(playerWarps, warp.warp().location().world());
                    default -> Optional.empty();
                };
        if (barred.isPresent()) {
            return new RecordResult(
                    RecordOutcome.SKIPPED, List.of("held_back=world_blacklist", "world=" + token(barred.get())));
        }
        return delegate.write(record, options);
    }

    private static Optional<WorldRef> barred(Supplier<WorldBlacklist> list, WorldRef world) {
        return list.get().bars(world) ? Optional.of(world) : Optional.empty();
    }

    private static String token(WorldRef world) {
        String name = world.name().strip().replaceAll("\\s+", "_");
        return name.isEmpty() ? "_" : name;
    }
}
