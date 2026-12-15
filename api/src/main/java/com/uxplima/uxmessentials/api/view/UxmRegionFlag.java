package com.uxplima.uxmessentials.api.view;

import java.util.Objects;

public record UxmRegionFlag(String name, String value) {

    public UxmRegionFlag {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
    }
}
