package com.uxplima.uxmessentials.api.bukkit.event.home;

import java.util.UUID;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmHomeEvent extends UxmPlayerEvent {

    private final int slot;

    protected UxmHomeEvent(UUID ownerId, String ownerName, int slot) {
        super(ownerId, ownerName);
        this.slot = slot;
    }

    public int getSlot() {
        return slot;
    }

    public int getSlotNumber() {
        return slot + 1;
    }
}
