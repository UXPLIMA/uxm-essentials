package com.uxplima.uxmessentials.teleport.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.domain.RtpSafeLocation;

public interface SafeLocationQueue {

    Optional<RtpSafeLocation> poll(WorldRef world);

    Optional<RtpSafeLocation> urgentSearch(WorldRef world);

    boolean hasQueue(WorldRef world);

    void requestRefill(WorldRef world);
}
