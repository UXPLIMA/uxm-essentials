package com.uxplima.uxmessentials.holograms.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ListHolograms {

    private final HologramRepository repository;
    private final Notifier notifier;

    public ListHolograms(HologramRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public List<Hologram> list(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        List<Hologram> all = repository.all();
        if (all.isEmpty()) {
            notifier.send(viewer, HologramsMessageKey.HOLOGRAM_LIST_EMPTY);
            return all;
        }
        notifier.send(viewer, HologramsMessageKey.HOLOGRAM_LIST_HEADER, Map.of("count", Integer.toString(all.size())));
        for (Hologram hologram : all) {
            notifier.send(
                    viewer,
                    HologramsMessageKey.HOLOGRAM_LIST_ENTRY,
                    Map.of("name", hologram.name().value(), "lines", Integer.toString(hologram.lineCount())));
        }
        return all;
    }
}
