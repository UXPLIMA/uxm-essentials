package com.uxplima.uxmessentials.homes.adapter.outbound.api;

import java.util.Objects;

import com.uxplima.uxmessentials.homes.application.CreateHomeAtSlot;
import com.uxplima.uxmessentials.homes.application.DeleteHome;
import com.uxplima.uxmessentials.homes.application.RelocateHome;
import com.uxplima.uxmessentials.homes.application.RenameHome;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record HomeApiWrites(CreateHomeAtSlot create, RelocateHome relocate, RenameHome rename, DeleteHome delete) {

    public HomeApiWrites {
        Objects.requireNonNull(create, "create");
        Objects.requireNonNull(relocate, "relocate");
        Objects.requireNonNull(rename, "rename");
        Objects.requireNonNull(delete, "delete");
    }
}
