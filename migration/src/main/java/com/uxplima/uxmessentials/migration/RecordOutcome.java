package com.uxplima.uxmessentials.migration;

import java.util.Locale;

public enum RecordOutcome {
    WRITTEN,

    SKIPPED,

    OVERWRITTEN,

    MERGED,

    PARTIAL,

    FAILED;

    public boolean ok() {
        return this != FAILED;
    }

    public String token() {
        return name().toLowerCase(Locale.ROOT);
    }
}
