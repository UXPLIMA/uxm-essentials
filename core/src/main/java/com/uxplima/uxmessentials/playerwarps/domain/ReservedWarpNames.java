package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.Objects;
import java.util.Set;

public final class ReservedWarpNames {

    private static final Set<String> RESERVED = Set.of(
            "set",
            "create",
            "delete",
            "del",
            "rename",
            "displayname",
            "description",
            "icon",
            "category",
            "access",
            "password",
            "price",
            "move",
            "info",
            "list",
            "search",
            "near",
            "favourite",
            "unfavourite",
            "rate",
            "manage",
            "members",
            "ban",
            "unban",
            "whitelist",
            "transfer",
            "sponsor",
            "withdraw",
            "admin",
            "restore",
            "purge",
            "setowner",
            "addwarps",
            "reload",
            "visibility",
            "edit");

    private ReservedWarpNames() {}

    public static boolean isReserved(PlayerWarpName name) {
        Objects.requireNonNull(name, "name");
        return RESERVED.contains(name.value());
    }

    public static Set<String> tokens() {
        return RESERVED;
    }
}
