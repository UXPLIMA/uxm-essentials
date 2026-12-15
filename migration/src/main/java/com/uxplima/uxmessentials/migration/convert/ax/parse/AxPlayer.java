package com.uxplima.uxmessentials.migration.convert.ax.parse;

import java.util.Objects;

public record AxPlayer(int id, String uuid, String name) {

    public AxPlayer {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(name, "name");
    }
}
