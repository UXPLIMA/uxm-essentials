package com.uxplima.uxmessentials.velocity.commandcontrol;

import java.util.Objects;

import com.velocitypowered.api.proxy.ProxyServer;
import net.luckperms.api.LuckPermsProvider;
import org.slf4j.Logger;

public final class ProxyGroupSources {

    private static final String LUCKPERMS = "luckperms";

    private ProxyGroupSources() {}

    public static ProxyGroupSource create(ProxyServer proxy, Logger logger) {
        Objects.requireNonNull(proxy, "proxy");
        Objects.requireNonNull(logger, "logger");
        if (!proxy.getPluginManager().isLoaded(LUCKPERMS)) {
            return ProxyGroupSource.empty();
        }
        try {
            return new LuckPermsProxyGroupSource(LuckPermsProvider.get());
        } catch (IllegalStateException notReady) {
            logger.warn(
                    "LuckPerms present but its API is not ready; group-scoped rules use the default list", notReady);
            return ProxyGroupSource.empty();
        }
    }
}
