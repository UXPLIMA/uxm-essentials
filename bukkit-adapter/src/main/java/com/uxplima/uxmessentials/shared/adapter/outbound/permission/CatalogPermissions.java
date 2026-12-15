package com.uxplima.uxmessentials.shared.adapter.outbound.permission;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.permissions.Permission;
import org.bukkit.plugin.PluginManager;

import com.uxplima.uxmessentials.shared.application.permission.PermissionCatalog;
import com.uxplima.uxmessentials.shared.application.permission.PermissionSpec;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CatalogPermissions {

    private final PluginManager plugins;
    private final Logger logger;
    private final List<Permission> registered = new ArrayList<>();

    public CatalogPermissions(PluginManager plugins, Logger logger) {
        this.plugins = Objects.requireNonNull(plugins, "plugins");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public int register() {
        for (PermissionSpec spec : PermissionCatalog.registrable()) {
            if (plugins.getPermission(spec.node()) != null) {
                continue;
            }
            try {
                Permission permission =
                        new Permission(spec.node(), spec.description(), BukkitPermissionDefaults.of(spec.fallback()));
                plugins.addPermission(permission);
                registered.add(permission);
            } catch (RuntimeException refused) {
                logger.log(Level.WARNING, "could not register permission " + spec.node(), refused);
            }
        }
        return registered.size();
    }

    public void unregister() {
        registered.forEach(plugins::removePermission);
        registered.clear();
    }
}
