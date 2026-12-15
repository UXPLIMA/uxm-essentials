package com.uxplima.uxmessentials.api.bukkit.event;

import org.bukkit.event.Event;

import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmEvent extends Event {

    protected UxmEvent() {
        super(false);
    }
}
