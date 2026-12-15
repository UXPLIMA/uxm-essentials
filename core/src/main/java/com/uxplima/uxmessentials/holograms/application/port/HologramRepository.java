package com.uxplima.uxmessentials.holograms.application.port;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramName;

public interface HologramRepository {

    Optional<Hologram> find(HologramName name);

    List<Hologram> all();

    boolean exists(HologramName name);

    void save(Hologram hologram);

    void delete(HologramName name);

    Set<UUID> manualViewers(HologramName name);

    void showTo(HologramName name, UUID viewer);

    void hideFrom(HologramName name, UUID viewer);

    Set<UUID> blacklisted(HologramName name);

    void addToBlacklist(HologramName name, UUID viewer);

    void removeFromBlacklist(HologramName name, UUID viewer);
}
