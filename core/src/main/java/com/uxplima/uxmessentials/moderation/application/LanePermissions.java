package com.uxplima.uxmessentials.moderation.application;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.shared.application.permission.PermissionScope;
import com.uxplima.uxmessentials.shared.application.permission.PermissionSnapshot;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.Nullable;

public final class LanePermissions implements Permissions {

    private final Permissions live;
    private final BooleanSupplier onServerThread;
    private final Logger log;

    public LanePermissions(Permissions live, BooleanSupplier onServerThread, Logger log) {
        this.live = Objects.requireNonNull(live, "live");
        this.onServerThread = Objects.requireNonNull(onServerThread, "onServerThread");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public boolean has(PlayerRef who, String node) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(node, "node");
        if (who.isSystem()) {
            return false;
        }
        Optional<Boolean> kept = PermissionScope.current().flatMap(snapshot -> snapshot.has(who, node));
        if (kept.isPresent()) {
            return kept.get();
        }
        if (onServerThread.getAsBoolean()) {
            Optional<Boolean> read = live.read(who, node);
            if (read.isPresent()) {
                return read.get();
            }
        }
        log.warn("event=moderation_permission_unread player={} node={} answer=held", who.name(), node);
        return true;
    }

    @Override
    public QuotaResult resolveQuota(PlayerRef who, QuotaFamily family, @Nullable WorldRef world, long configDefault) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(family, "family");
        if (who.isSystem()) {
            return configDefault == -1 ? QuotaResult.unlimited() : QuotaResult.limited(configDefault);
        }
        Optional<QuotaResult> kept =
                PermissionScope.current().flatMap(snapshot -> snapshot.quota(who, family, world, configDefault));
        if (kept.isPresent()) {
            return kept.get();
        }
        if (onServerThread.getAsBoolean()) {
            return live.resolveQuota(who, family, world, configDefault);
        }
        log.warn("event=moderation_permission_unread player={} node={} answer=0", who.name(), family.node());
        return QuotaResult.limited(0);
    }

    static PermissionSnapshot.Builder capture(Permissions live, PlayerRef actor) {
        PermissionSnapshot.Builder snapshot = PermissionSnapshot.from(live);
        if (!actor.isSystem()) {
            for (String kind : SanctionDurationLimit.KINDS) {
                snapshot.quota(actor, SanctionDurationLimit.family(kind), null, SanctionDurationLimit.NO_NODE_FALLBACK);
            }
        }
        return snapshot;
    }
}
