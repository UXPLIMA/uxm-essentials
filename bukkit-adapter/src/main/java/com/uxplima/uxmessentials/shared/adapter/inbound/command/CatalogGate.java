package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.adapter.outbound.permission.CatalogPermissionCheck;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CatalogGate {

    private CatalogGate() {}

    public static Gate permission(String node) {
        Objects.requireNonNull(node, "node");
        Gate rule = Gate.when(sender -> CatalogPermissionCheck.has(sender, node));
        return Gate.permission(node).or(rule).and(rule);
    }
}
