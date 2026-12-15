package com.uxplima.uxmessentials.redis;

import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import com.uxplima.uxmessentials.shared.network.RedisTransportFactory;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmEssentialsRedisPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        getServer()
                .getServicesManager()
                .register(
                        RedisTransportFactory.class, new LettuceRedisTransportFactory(), this, ServicePriority.Normal);
        getLogger().info("redis transport factory registered; uxmEssentials will use it when network.transport=redis");
    }

    @Override
    public void onDisable() {
        getServer().getServicesManager().unregisterAll(this);
    }
}
