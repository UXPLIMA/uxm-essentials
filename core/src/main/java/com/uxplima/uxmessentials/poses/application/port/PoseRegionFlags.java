package com.uxplima.uxmessentials.poses.application.port;

import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.shared.domain.Position;

public interface PoseRegionFlags {

    boolean deniesPose(Position where, PoseType type);
}
