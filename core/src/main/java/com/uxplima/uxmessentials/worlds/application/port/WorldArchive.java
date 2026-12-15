package com.uxplima.uxmessentials.worlds.application.port;

import java.util.List;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.worlds.domain.BackupId;
import com.uxplima.uxmessentials.worlds.domain.BackupRef;
import com.uxplima.uxmessentials.worlds.domain.WorldError;
import com.uxplima.uxmessentials.worlds.domain.WorldName;

public interface WorldArchive {

    Result<BackupId, WorldError> backup(PlayerRef initiator, WorldName world);

    List<BackupRef> list(WorldName world);

    Result<Unit, WorldError> restore(PlayerRef initiator, WorldName world, BackupId id);
}
