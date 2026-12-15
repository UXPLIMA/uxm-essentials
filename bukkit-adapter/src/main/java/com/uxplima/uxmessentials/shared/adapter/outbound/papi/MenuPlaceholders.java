package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

public interface MenuPlaceholders {

    boolean inMenu(UUID player);

    Optional<String> openedMenu(UUID player);

    Optional<String> lastMenu(UUID player);

    OptionalInt page(UUID player);

    OptionalInt rows(UUID player);

    Optional<String> argument(UUID player, String name);
}
