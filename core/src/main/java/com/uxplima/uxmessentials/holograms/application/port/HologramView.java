package com.uxplima.uxmessentials.holograms.application.port;

import java.util.UUID;

import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramName;

public interface HologramView {

    void render(Hologram hologram);

    void despawn(HologramName name);

    void applyManualViewer(HologramName name, UUID viewer, boolean visible);
}
