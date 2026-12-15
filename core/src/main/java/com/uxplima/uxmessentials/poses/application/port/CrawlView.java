package com.uxplima.uxmessentials.poses.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public interface CrawlView {

    void hold(PlayerRef who, Position feet);

    void release(PlayerRef who);
}
