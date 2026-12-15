package com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata;

import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

public final class PlayerDataFilesAccess {

    private PlayerDataFilesAccess() {}

    public static ReentrantLock lockOf(UUID player) {
        return PlayerDataFiles.lockOf(player);
    }
}
