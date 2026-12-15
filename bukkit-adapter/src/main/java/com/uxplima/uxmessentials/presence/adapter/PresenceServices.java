package com.uxplima.uxmessentials.presence.adapter;

import java.util.Objects;

import com.uxplima.uxmessentials.presence.application.ClearAfkOnActivity;
import com.uxplima.uxmessentials.presence.application.ClearNick;
import com.uxplima.uxmessentials.presence.application.MarkAfk;
import com.uxplima.uxmessentials.presence.application.NickOwners;
import com.uxplima.uxmessentials.presence.application.SetNick;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record PresenceServices(
        MarkAfk markAfk, ClearAfkOnActivity clearAfk, SetNick setNick, ClearNick clearNick, NickOwners nickOwners) {

    public PresenceServices {
        Objects.requireNonNull(markAfk, "markAfk");
        Objects.requireNonNull(clearAfk, "clearAfk");
        Objects.requireNonNull(setNick, "setNick");
        Objects.requireNonNull(clearNick, "clearNick");
        Objects.requireNonNull(nickOwners, "nickOwners");
    }
}
