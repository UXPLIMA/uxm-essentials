package com.uxplima.uxmessentials.poses.application.port;

import java.util.Objects;

public record SeatHandle(String id) {

    public SeatHandle {
        Objects.requireNonNull(id, "id");
    }

    public static SeatHandle of(String id) {
        return new SeatHandle(id);
    }
}
