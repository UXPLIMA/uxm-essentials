package com.uxplima.uxmessentials.migration.convert.litebans.parse;

import java.util.Objects;
import java.util.Optional;

public record LiteBansRow(
        String uuid,
        Optional<String> ip,
        Optional<String> reason,
        String bannedByUuid,
        Optional<String> bannedByName,
        long time,
        long until,
        boolean ipban,
        boolean ipbanWildcard,
        boolean active,
        Optional<Boolean> warned) {

    public LiteBansRow {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(ip, "ip");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(bannedByUuid, "bannedByUuid");
        Objects.requireNonNull(bannedByName, "bannedByName");
        Objects.requireNonNull(warned, "warned");
    }

    public boolean isPermanent() {
        return until <= 0L;
    }
}
