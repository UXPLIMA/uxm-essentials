package com.uxplima.uxmessentials.teleport.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchArea;

public interface RtpAreaSource {

    Optional<SafeSearchArea> areaFor(WorldRef world);
}
