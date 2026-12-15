package com.uxplima.uxmessentials.shared.adapter.outbound.permission;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import com.uxplima.uxmessentials.shared.adapter.outbound.OwningThreadReads;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitPermissions implements Permissions {

    private final MetaSource meta;
    private final OwningThreadReads reads;

    public BukkitPermissions(MetaSource meta, OwningThreadReads reads) {
        this.meta = Objects.requireNonNull(meta, "meta");
        this.reads = Objects.requireNonNull(reads, "reads");
    }

    @Override
    public boolean has(PlayerRef who, String node) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(node, "node");
        return reads.forPlayer(who, () -> hasNow(who, node), false, false);
    }

    @Override
    public Optional<Boolean> read(PlayerRef who, String node) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(node, "node");
        return reads.forPlayer(who, () -> Optional.of(hasNow(who, node)), Optional.of(false), Optional.empty());
    }

    private static boolean hasNow(PlayerRef who, String node) {
        Player player = Bukkit.getPlayer(who.uuid());
        return player != null && CatalogPermissionCheck.has(player, node);
    }

    @Override
    public QuotaResult resolveQuota(PlayerRef who, QuotaFamily family, @Nullable WorldRef world, long configDefault) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(family, "family");
        QuotaResult offline = offlineQuota(family, world, configDefault);
        return reads.forPlayer(who, () -> resolveNow(who, family, world, configDefault), offline, offline);
    }

    private QuotaResult resolveNow(PlayerRef who, QuotaFamily family, @Nullable WorldRef world, long configDefault) {
        QuotaNodeReducer reducer = reducer(family, world, configDefault);
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return reducer.result();
        }
        foldEffectiveNodes(player, reducer);
        foldMeta(who, family, world, reducer);
        return reducer.result();
    }

    private static QuotaResult offlineQuota(QuotaFamily family, @Nullable WorldRef world, long configDefault) {
        return reducer(family, world, configDefault).result();
    }

    private static QuotaNodeReducer reducer(QuotaFamily family, @Nullable WorldRef world, long configDefault) {
        QuotaNodeReducer reducer = new QuotaNodeReducer(family, world == null ? null : world.name());
        reducer.seedDefault(configDefault);
        return reducer;
    }

    private static void foldEffectiveNodes(Player player, QuotaNodeReducer reducer) {
        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            if (info.getValue()) {
                reducer.offerNode(info.getPermission());
            }
        }
    }

    private void foldMeta(PlayerRef who, QuotaFamily family, @Nullable WorldRef world, QuotaNodeReducer reducer) {
        OptionalLong unscoped = meta.metaValue(who.uuid(), family.node());
        if (unscoped.isPresent()) {
            reducer.offerMeta(unscoped.getAsLong());
        }
        if (world != null) {
            OptionalLong scoped = meta.metaValue(who.uuid(), family.node() + "." + world.name());
            scoped.ifPresent(reducer::offerMeta);
        }
    }
}
