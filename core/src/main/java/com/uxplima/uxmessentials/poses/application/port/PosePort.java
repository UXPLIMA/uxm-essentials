package com.uxplima.uxmessentials.poses.application.port;

import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PosePort {

    void applyPose(PlayerRef who, PoseType pose);

    void clearPose(PlayerRef who);

    boolean reveal(PlayerRef who);
}
