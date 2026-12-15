package com.uxplima.uxmessentials.shared.adapter.outbound.claim;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.ClaimProvider;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmlib.claim.ClaimProviders;
import com.uxplima.uxmlib.claim.ClaimProvidersConfig;
import com.uxplima.uxmlib.claim.ClaimSettings;
import com.uxplima.uxmlib.claim.ClaimWorld;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LibraryClaims {

    private LibraryClaims() {}

    public static ClaimProvider detectAll(ClaimProvidersConfig config, Plugin plugin, Server server, Logger log) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(log, "log");
        return adapt(ClaimProviders.detectAll(config, plugin, server, EngineLog.of(log)));
    }

    public static ClaimProvidersConfig read(ConfigStore config, Logger log) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(log, "log");
        return ClaimProvidersConfig.from(settings(config), EngineLog.of(log));
    }

    public static List<String> candidateKeys() {
        return ClaimProviders.candidateKeys();
    }

    private static ClaimSettings settings(ConfigStore config) {
        return new ClaimSettings() {

            @Override
            public List<String> keys(String path) {
                return config.getKeys(path);
            }

            @Override
            public boolean getBoolean(String path, boolean fallback) {
                return config.getBoolean(path, fallback);
            }

            @Override
            public String getString(String path, String fallback) {
                return config.getString(path, fallback);
            }
        };
    }

    private static ClaimProvider adapt(com.uxplima.uxmlib.claim.ClaimProvider provider) {
        return new ClaimProvider() {

            @Override
            public boolean active() {
                return provider.active();
            }

            @Override
            public Optional<ClaimLookup> claimAt(WorldRef world, int blockX, int blockZ) {
                Objects.requireNonNull(world, "world");
                return provider.claimAt(new ClaimWorld(world.uid(), world.name()), blockX, blockZ)
                        .map(LibraryClaims::adapt);
            }
        };
    }

    private static ClaimProvider.ClaimLookup adapt(com.uxplima.uxmlib.claim.ClaimProvider.ClaimLookup lookup) {
        return new ClaimProvider.ClaimLookup() {

            @Override
            public boolean isTrusted(UUID player) {
                return lookup.isTrusted(player);
            }

            @Override
            public boolean isBanned(UUID player) {
                return lookup.isBanned(player);
            }

            @Override
            public boolean isOwner(UUID player) {
                return lookup.isOwner(player);
            }

            @Override
            public Optional<UUID> owner() {
                return lookup.owner();
            }
        };
    }
}
