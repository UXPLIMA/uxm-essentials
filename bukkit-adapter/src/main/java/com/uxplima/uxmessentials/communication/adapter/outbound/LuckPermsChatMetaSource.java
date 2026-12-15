package com.uxplima.uxmessentials.communication.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.model.user.User;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class LuckPermsChatMetaSource implements ChatMetaSource {

    private final LuckPerms luckPerms;

    public LuckPermsChatMetaSource(LuckPerms luckPerms) {
        this.luckPerms = Objects.requireNonNull(luckPerms, "luckPerms");
    }

    @Override
    public ChatMeta metaFor(UUID who) {
        Objects.requireNonNull(who, "who");
        User user = luckPerms.getUserManager().getUser(who);
        if (user == null) {
            return ChatMeta.empty();
        }
        CachedMetaData meta = user.getCachedData().getMetaData();
        return new ChatMeta(orEmpty(meta.getPrefix()), orEmpty(meta.getSuffix()), group(meta.getPrimaryGroup()));
    }

    private static String orEmpty(@Nullable String affix) {
        return affix == null ? "" : affix;
    }

    private static Optional<String> group(@Nullable String primaryGroup) {
        return primaryGroup == null || primaryGroup.isBlank() ? Optional.empty() : Optional.of(primaryGroup);
    }
}
