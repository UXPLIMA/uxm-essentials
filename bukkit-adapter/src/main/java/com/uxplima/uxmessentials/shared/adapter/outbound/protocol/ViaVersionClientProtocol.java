package com.uxplima.uxmessentials.shared.adapter.outbound.protocol;

import java.lang.reflect.Method;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.application.port.ClientProtocol;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ViaVersionClientProtocol implements ClientProtocol {

    private static final String VIAVERSION = "ViaVersion";
    private static final String VIA_CLASS = "com.viaversion.viaversion.api.Via";

    private final Logger log;

    private @Nullable Method getApi;
    private @Nullable Method getPlayerVersion;
    private boolean unavailableLogged;

    public ViaVersionClientProtocol(Logger log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public static ClientProtocol bind(Server server, Logger log) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(log, "log");
        Plugin via = server.getPluginManager().getPlugin(VIAVERSION);
        if (via == null || !via.isEnabled()) {
            return ClientProtocol.UNAVAILABLE;
        }
        log.info("event=client_protocol_source source=viaversion");
        return new ViaVersionClientProtocol(log);
    }

    @Override
    public int protocolVersion(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        try {
            return read(who.uuid());
        } catch (Throwable failure) {
            return degrade(failure);
        }
    }

    private int read(UUID player) throws ReflectiveOperationException {
        if (getApi == null) {
            getApi = Class.forName(VIA_CLASS).getMethod("getAPI");
        }
        Object api = getApi.invoke(null);
        if (api == null) {
            return UNKNOWN;
        }
        if (getPlayerVersion == null) {
            getPlayerVersion = api.getClass().getMethod("getPlayerVersion", UUID.class);
        }
        Object version = getPlayerVersion.invoke(api, player);
        return version instanceof Number number ? number.intValue() : UNKNOWN;
    }

    private int degrade(Throwable cause) {
        if (!unavailableLogged) {
            unavailableLogged = true;
            log.warn("event=client_protocol_lookup_failed source=viaversion reason={}", cause);
        }
        return UNKNOWN;
    }
}
