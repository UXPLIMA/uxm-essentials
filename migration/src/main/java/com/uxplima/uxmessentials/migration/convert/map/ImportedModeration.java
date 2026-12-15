package com.uxplima.uxmessentials.migration.convert.map;

import java.util.Objects;

import com.uxplima.uxmessentials.moderation.domain.ModerationProfile;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ImportedModeration(ModerationProfile profile, boolean hasMute, boolean hasJail) {

    public ImportedModeration {
        Objects.requireNonNull(profile, "profile");
    }
}
