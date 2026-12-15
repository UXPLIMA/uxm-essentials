package com.uxplima.uxmessentials.communication.adapter;

import java.util.concurrent.atomic.AtomicBoolean;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ChatLock {

    private final AtomicBoolean locked = new AtomicBoolean(false);

    public boolean toggle() {
        boolean current;
        boolean next;
        do {
            current = locked.get();
            next = !current;
        } while (!locked.compareAndSet(current, next));
        return next;
    }

    public boolean isLocked() {
        return locked.get();
    }
}
