package com.uxplima.uxmessentials.homes.application;

import java.util.Objects;

import com.uxplima.uxmessentials.homes.domain.HomeCost;

public record HomeChargeSettings(HomeCost create, HomeCost relocate, HomeCost teleport) {

    public HomeChargeSettings {
        Objects.requireNonNull(create, "create");
        Objects.requireNonNull(relocate, "relocate");
        Objects.requireNonNull(teleport, "teleport");
    }

    public HomeCost forKind(HomeChargeKind kind) {
        Objects.requireNonNull(kind, "kind");
        return switch (kind) {
            case CREATE -> create;
            case RELOCATE -> relocate;
            case TELEPORT -> teleport;
        };
    }

    public static HomeChargeSettings allFree() {
        HomeCost free = HomeCost.free();
        return new HomeChargeSettings(free, free, free);
    }
}
