package com.uxplima.uxmessentials.shared.adapter.outbound.permission;

import java.util.Objects;

import org.bukkit.permissions.Permissible;

import com.uxplima.uxmessentials.shared.application.permission.CatalogDefaults;
import com.uxplima.uxmessentials.shared.application.permission.PermissionHolder;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CatalogPermissionCheck {

    private CatalogPermissionCheck() {}

    public static boolean has(Permissible who, String node) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(node, "node");
        return CatalogDefaults.holds(new Holder(who), node);
    }

    private record Holder(Permissible who) implements PermissionHolder {

        @Override
        public boolean isPermissionSet(String node) {
            return who.isPermissionSet(node);
        }

        @Override
        public boolean hasPermission(String node) {
            return who.hasPermission(node);
        }

        @Override
        public boolean isOp() {
            return who.isOp();
        }
    }
}
