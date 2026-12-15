package com.uxplima.uxmessentials.kits.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.kits.application.port.KitClaimStore;
import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ListKits {

    private final KitRepository repository;
    private final Permissions permissions;
    private final KitClaimStore claims;
    private final Notifier notifier;

    public ListKits(KitRepository repository, Permissions permissions, KitClaimStore claims, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public List<KitDefinition> available(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        return repository.all().stream().filter(kit -> claimable(viewer, kit)).toList();
    }

    public List<KitDefinition> list(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        List<KitDefinition> visible = available(viewer);
        if (visible.isEmpty()) {
            notifier.send(viewer, KitsMessageKey.KIT_LIST_EMPTY);
            return visible;
        }
        notifier.send(viewer, KitsMessageKey.KIT_LIST_HEADER, Map.of("count", Integer.toString(visible.size())));
        for (KitDefinition kit : visible) {
            notifier.send(
                    viewer,
                    KitsMessageKey.KIT_LIST_ENTRY,
                    Map.of("kit", kit.id().value()));
        }
        return visible;
    }

    private boolean claimable(PlayerRef viewer, KitDefinition kit) {
        if (kit.requiresPermission() && !permissions.has(viewer, KitAccess.permissionNode(kit))) {
            return false;
        }
        return !(kit.isOneTime() && claims.hasClaimed(viewer, kit.id()));
    }
}
