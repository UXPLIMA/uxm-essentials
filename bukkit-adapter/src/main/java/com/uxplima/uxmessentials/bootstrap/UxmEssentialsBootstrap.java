package com.uxplima.uxmessentials.bootstrap;

import org.bukkit.plugin.java.JavaPlugin;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.bootstrap.PluginProviderContext;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmEssentialsBootstrap implements PluginBootstrap {

    @Override
    public void bootstrap(BootstrapContext context) {}

    @Override
    public JavaPlugin createPlugin(PluginProviderContext context) {
        return new UxmEssentialsPlugin();
    }
}
