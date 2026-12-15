package com.uxplima.uxmessentials.bootstrap;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;

import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.bootstrap.di.CloseableResources;
import com.uxplima.uxmessentials.bootstrap.di.PluginModule;
import com.uxplima.uxmessentials.poses.adapter.outbound.WorldGuardPoseFlagRegistrar;
import com.uxplima.uxmessentials.shared.adapter.outbound.chat.UxmChatStepBack;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.CatalogPermissions;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyleTags;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.ThemeFile;
import com.uxplima.uxmessentials.shared.adapter.outbound.worldguard.WorldGuardSetPwarpFlagRegistrar;
import com.uxplima.uxmessentials.worlds.adapter.outbound.WorldGeneratorResolver;
import com.uxplima.uxmlib.command.CommandGates;
import com.uxplima.uxmlib.command.GateVisibility;
import com.uxplima.uxmlib.text.style.Theme;
import org.bstats.bukkit.Metrics;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public class UxmEssentialsPlugin extends JavaPlugin {

    private @Nullable CloseableResources resources;
    private @Nullable CatalogPermissions permissions;
    private @Nullable Metrics metrics;

    @Override
    public void onLoad() {
        WorldGuardPoseFlagRegistrar.register(getServer(), getLogger());
        WorldGuardSetPwarpFlagRegistrar.register(getServer(), getLogger());
    }

    @Override
    public void onEnable() {
        StartupBanner.lines(getPluginMeta().getVersion()).forEach(getLogger()::info);

        long startTime = System.currentTimeMillis();

        getLogger().info("[1/5] Registering permissions...");
        CatalogPermissions permissions = new CatalogPermissions(getServer().getPluginManager(), getLogger());
        this.permissions = permissions;
        getLogger().info("       " + permissions.register() + " permission nodes registered.");

        getLogger().info("[2/5] Writing default resources...");
        DefaultResources.writeInto(
                getDataFolder().toPath(), getLogger(), getPluginMeta().getVersion());

        try {
            Theme theme = ThemeFile.theme(getDataFolder().toPath());
            StyleTags.use(theme);
        } catch (RuntimeException unreadableTheme) {
            getLogger().log(Level.WARNING, "using the shipped colours: " + unreadableTheme.getMessage());
        }

        getLogger().info("[3/5] Wiring core modules and persistence...");
        CloseableResources wired = PluginModule.wire(this);
        this.resources = wired;

        getLogger().info("[4/5] Registering command handlers...");
        GateVisibility gates = GateVisibility.listen(this);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            var registrar = event.registrar();
            UxmChatStepBack chat = new UxmChatStepBack(getServer());
            List<String> left = new ArrayList<>();
            gates.clear();
            wired.commands().forEach(command -> {
                try {
                    if (chat.coversCommand(command.commandId())) {
                        left.add(command.commandId());
                        return;
                    }
                    LiteralCommandNode<CommandSourceStack> node = command.build();
                    registrar.register(node, command.description(), command.aliases());
                    if (CommandGates.hasGates(node)) {
                        gates.add(node, command.aliases());
                    }
                } catch (RuntimeException failure) {
                    getLogger()
                            .log(
                                    Level.SEVERE,
                                    "failed to register command "
                                            + command.getClass().getSimpleName() + ", skipped",
                                    failure);
                }
            });
            if (!left.isEmpty()) {
                getLogger().info("Left to uxmChat: /" + String.join(", /", left));
            }
        });

        getLogger().info("[5/5] Registering listener hooks...");
        getServer().getPluginManager().registerEvents(new WorldPhaseListener(wired.worldPhase(), getLogger()), this);
        wired.listeners().forEach(listener -> {
            try {
                getServer().getPluginManager().registerEvents(listener, this);
            } catch (RuntimeException failure) {
                getLogger()
                        .log(
                                Level.SEVERE,
                                "failed to register listener "
                                        + listener.getClass().getSimpleName() + ", skipped",
                                failure);
            }
        });

        int bStatsId = 31811;
        this.metrics = new Metrics(this, bStatsId);

        long loadTime = System.currentTimeMillis() - startTime;
        getLogger().info("╔══════════════════════════════════════════════════════════╗");
        getLogger().info("║  UxmEssentials enabled successfully in " + loadTime + "ms!          ║");
        getLogger().info("╚══════════════════════════════════════════════════════════╝");
    }

    @Override
    public @Nullable ChunkGenerator getDefaultWorldGenerator(String worldName, @Nullable String id) {
        CloseableResources wired = this.resources;
        WorldGeneratorResolver resolver = wired == null ? null : wired.worldGeneratorResolver();
        if (resolver == null) {
            getLogger()
                    .warning("World '" + worldName + "' asked for our generator, but the worlds module is off,"
                            + " so it will generate as normal terrain. Enable the worlds module in"
                            + " modules/worlds/config.conf, or drop the generator line for this world.");
            return null;
        }
        ChunkGenerator generator = resolveGenerator(resolver, id);
        if (generator == null) {
            getLogger()
                    .warning("World '" + worldName + "' asked for generator '" + id + "', which is not one of"
                            + " ours, so it will generate as normal terrain. The built-in ids are void and flat.");
        }
        return generator;
    }

    static @Nullable ChunkGenerator resolveGenerator(@Nullable WorldGeneratorResolver resolver, @Nullable String id) {
        return resolver == null || id == null ? null : resolver.resolve(id).orElse(null);
    }

    @Override
    public void onDisable() {
        getLogger().info("Disabling UxmEssentials...");
        CloseableResources wired = this.resources;
        if (wired != null) {
            getLogger().info("Closing active modules and dependencies...");
            wired.close();
            this.resources = null;
        }
        Metrics running = this.metrics;
        if (running != null) {
            running.shutdown();
            this.metrics = null;
        }
        CatalogPermissions declared = this.permissions;
        if (declared != null) {
            declared.unregister();
            this.permissions = null;
        }
        getLogger().info("UxmEssentials has been disabled!");
    }
}
