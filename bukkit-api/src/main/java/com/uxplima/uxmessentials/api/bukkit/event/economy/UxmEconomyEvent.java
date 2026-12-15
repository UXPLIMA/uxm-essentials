package com.uxplima.uxmessentials.api.bukkit.event.economy;

import java.util.UUID;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmEconomyEvent extends UxmPlayerEvent {

    protected UxmEconomyEvent(UUID ownerId, String ownerName) {
        super(ownerId, ownerName);
    }
}
