package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record EssXModeration(Optional<EssXMute> mute, Optional<EssXJail> jail) {

    private static final EssXModeration NONE = new EssXModeration(Optional.empty(), Optional.empty());

    public EssXModeration {
        Objects.requireNonNull(mute, "mute");
        Objects.requireNonNull(jail, "jail");
    }

    public static EssXModeration none() {
        return NONE;
    }

    public boolean isEmpty() {
        return mute.isEmpty() && jail.isEmpty();
    }
}
