package com.uxplima.uxmessentials.poses.application;

import com.uxplima.uxmessentials.poses.application.port.PoseRegionGate;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class AllowAllRegionGate implements PoseRegionGate {

    @Override
    public boolean canPose(PlayerRef who, Position where, PoseType type) {
        return true;
    }
}
