package com.uxplima.uxmessentials.skin.domain;

import org.jspecify.annotations.NullMarked;

@NullMarked
public enum SkinModel {
    CLASSIC,
    SLIM;

    public static SkinModel of(boolean slim) {
        return slim ? SLIM : CLASSIC;
    }

    public boolean slim() {
        return this == SLIM;
    }
}
