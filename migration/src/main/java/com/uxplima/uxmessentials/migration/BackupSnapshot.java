package com.uxplima.uxmessentials.migration;

import org.jspecify.annotations.NullMarked;

@NullMarked
@FunctionalInterface
public interface BackupSnapshot {

    String take();
}
