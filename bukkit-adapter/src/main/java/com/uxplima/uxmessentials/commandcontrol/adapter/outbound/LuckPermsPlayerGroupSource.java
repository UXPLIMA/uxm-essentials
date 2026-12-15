package com.uxplima.uxmessentials.commandcontrol.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class LuckPermsPlayerGroupSource implements PlayerGroupSource {

    private final LuckPerms luckPerms;

    public LuckPermsPlayerGroupSource(LuckPerms luckPerms) {
        this.luckPerms = Objects.requireNonNull(luckPerms, "luckPerms");
    }

    @Override
    public Optional<String> groupOf(UUID who) {
        Objects.requireNonNull(who, "who");
        User user = luckPerms.getUserManager().getUser(who);
        if (user == null) {
            return Optional.empty();
        }
        return group(user.getCachedData().getMetaData().getPrimaryGroup());
    }

    private static Optional<String> group(@Nullable String primaryGroup) {
        return primaryGroup == null || primaryGroup.isBlank() ? Optional.empty() : Optional.of(primaryGroup);
    }
}
