package com.uxplima.uxmessentials.shared.adapter.outbound.integration;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public enum IntegrationFamily {
    PERMISSIONS(DoctorMessageKey.PLUGINS_PERMISSIONS),
    ECONOMY(DoctorMessageKey.PLUGINS_ECONOMY),
    PLACEHOLDERS(DoctorMessageKey.PLUGINS_PLACEHOLDERS),
    ITEMS(DoctorMessageKey.PLUGINS_ITEMS),
    CLAIMS(DoctorMessageKey.PLUGINS_CLAIMS),
    REGIONS(DoctorMessageKey.PLUGINS_REGIONS),
    MAPS(DoctorMessageKey.PLUGINS_MAPS),
    VOTE(DoctorMessageKey.PLUGINS_VOTE),
    BEDROCK(DoctorMessageKey.PLUGINS_BEDROCK),
    LOGIN(DoctorMessageKey.PLUGINS_LOGIN),
    VANISH(DoctorMessageKey.PLUGINS_VANISH),
    COMBAT(DoctorMessageKey.PLUGINS_COMBAT),
    PROTOCOL(DoctorMessageKey.PLUGINS_PROTOCOL),
    CONDITIONS(DoctorMessageKey.PLUGINS_CONDITIONS);

    private final DoctorMessageKey line;

    IntegrationFamily(DoctorMessageKey line) {
        this.line = Objects.requireNonNull(line, "line");
    }

    public DoctorMessageKey line() {
        return line;
    }
}
