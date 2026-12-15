package com.uxplima.uxmessentials.migration;

public enum ImportMode {
    LIVE,

    DRY_RUN;

    public boolean isDryRun() {
        return this == DRY_RUN;
    }
}
