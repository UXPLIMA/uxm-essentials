package com.uxplima.uxmessentials.worlds.adapter;

import java.util.Objects;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.worlds.domain.NetworkWorld;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldScope {

    private static final Pattern RECORDABLE = Pattern.compile("[A-Za-z0-9_.-]{1,64}");

    private WorldScope() {}

    public static String of(boolean enabled, String serverName) {
        Objects.requireNonNull(serverName, "serverName");
        return records(enabled, serverName) ? serverName : NetworkWorld.UNSCOPED;
    }

    public static boolean records(boolean enabled, String serverName) {
        Objects.requireNonNull(serverName, "serverName");
        return enabled
                && !NetworkConfig.isDefaultServerName(serverName)
                && !serverName.equals(NetworkWorld.UNSCOPED)
                && RECORDABLE.matcher(serverName).matches();
    }
}
