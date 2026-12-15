package com.uxplima.uxmessentials.worlds.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.worlds.application.port.WorldEngine;
import com.uxplima.uxmessentials.worlds.domain.AccessDecision;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.WorldProperties;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldAccessPolicy {

    public static final String BYPASS_NODE = DestinationPermissions.WORLD_ACCESS_BYPASS;

    private final Permissions permissions;
    private final WorldEngine engine;

    public WorldAccessPolicy(Permissions permissions, WorldEngine engine) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.engine = Objects.requireNonNull(engine, "engine");
    }

    public static String enterNode(WorldName name) {
        return DestinationPermissions.worldEnter(name.value());
    }

    public AccessDecision decide(PlayerRef who, ManagedWorld world) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(world, "world");
        if (permissions.has(who, BYPASS_NODE)) {
            return AccessDecision.ALLOWED;
        }
        if (world.settings().get(WorldProperties.ACCESS_RESTRICTED) && !permissions.has(who, enterNode(world.name()))) {
            return AccessDecision.DENIED_PERMISSION;
        }
        int limit = world.settings().get(WorldProperties.PLAYER_LIMIT);
        if (limit > 0 && engine.playerCount(world.name()) >= limit) {
            return AccessDecision.DENIED_FULL;
        }
        return AccessDecision.ALLOWED;
    }

    public AccessDecision decideAhead(PlayerRef who, ManagedWorld world) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(world, "world");
        if (permissions.has(who, BYPASS_NODE)) {
            return AccessDecision.ALLOWED;
        }
        if (world.settings().get(WorldProperties.ACCESS_RESTRICTED) && !permissions.has(who, enterNode(world.name()))) {
            return AccessDecision.DENIED_PERMISSION;
        }
        return AccessDecision.ALLOWED;
    }
}
