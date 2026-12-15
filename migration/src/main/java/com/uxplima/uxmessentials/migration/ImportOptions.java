package com.uxplima.uxmessentials.migration;

import java.nio.file.Path;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record ImportOptions(Path sourcePath, ImportMode mode, ConflictPolicy onConflict, BalancePolicy balancePolicy) {

    public ImportOptions {
        Objects.requireNonNull(sourcePath, "sourcePath");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(onConflict, "onConflict");
        Objects.requireNonNull(balancePolicy, "balancePolicy");
    }

    public static ImportOptions live(Path sourcePath) {
        return new ImportOptions(
                sourcePath, ImportMode.LIVE, ConflictPolicy.defaultPolicy(), BalancePolicy.defaultPolicy());
    }

    public ImportOptions asDryRun() {
        return new ImportOptions(sourcePath, ImportMode.DRY_RUN, onConflict, balancePolicy);
    }

    public boolean isDryRun() {
        return mode.isDryRun();
    }
}
