package com.uxplima.uxmessentials.shared.adapter.outbound.cooldown;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.adapter.outbound.OwningThreadReads;
import com.uxplima.uxmessentials.shared.application.ledger.CooldownTiers;
import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PdcCooldowns implements Cooldowns {

    public static final String KEY_PREFIX = "cooldown-";

    private static final String LABEL_FEATURE_PREFIX = "cooldown.";

    private final PdcKeys keys;
    private final Permissions permissions;
    private final Clock clock;
    private final OwningThreadReads reads;

    public PdcCooldowns(Plugin plugin, Permissions permissions, Clock clock, OwningThreadReads reads) {
        Objects.requireNonNull(plugin, "plugin");
        this.keys = new PdcKeys(plugin, KEY_PREFIX);
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.reads = Objects.requireNonNull(reads, "reads");
    }

    @Override
    public Result<Unit, Duration> check(PlayerRef who, CooldownKind kind) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kind, "kind");
        if (permissions.has(who, kind.bypassNode())) {
            return Result.ok();
        }
        return gate(who, keys.forName(kind.stampScope()));
    }

    @Override
    public void stamp(PlayerRef who, CooldownKind kind) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kind, "kind");
        if (permissions.has(who, kind.bypassNode())) {
            return;
        }
        long seconds = CooldownTiers.waitSeconds(permissions, who, kind);
        writeStamp(who, keys.forName(kind.stampScope()), seconds);
    }

    @Override
    public Result<Unit, Duration> checkLabel(PlayerRef who, String label) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(label, "label");
        if (permissions.has(who, SharedPermissions.cooldownBypass(label))) {
            return Result.ok();
        }
        return gate(who, keys.forName(LABEL_FEATURE_PREFIX + label));
    }

    @Override
    public void stampLabel(PlayerRef who, String label) {
        stampLabel(who, label, Duration.ZERO);
    }

    @Override
    public void stampLabel(PlayerRef who, String label, Duration configDefault) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(configDefault, "configDefault");
        if (permissions.has(who, SharedPermissions.cooldownBypass(label))) {
            return;
        }
        long seconds = CooldownTiers.labelWaitSeconds(permissions, who, label, configDefault.toSeconds());
        writeStamp(who, keys.forName(LABEL_FEATURE_PREFIX + label), seconds);
    }

    private Result<Unit, Duration> gate(PlayerRef who, NamespacedKey key) {
        Result<Unit, Duration> open = Result.ok();
        return reads.forPlayer(who, () -> readGate(who, key), open, open);
    }

    private Result<Unit, Duration> readGate(PlayerRef who, NamespacedKey key) {
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return Result.ok();
        }
        long readyAt = player.getPersistentDataContainer().getOrDefault(key, PersistentDataType.LONG, 0L);
        long now = clock.millis();
        return now >= readyAt ? Result.ok() : Result.err(Duration.ofMillis(readyAt - now));
    }

    private void writeStamp(PlayerRef who, NamespacedKey key, long seconds) {
        if (seconds <= 0) {
            return;
        }
        var unused = reads.forPlayer(who, () -> stampOnOwner(who, key, seconds), false, false);
    }

    private boolean stampOnOwner(PlayerRef who, NamespacedKey key, long seconds) {
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return false;
        }
        long now = clock.millis();
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        for (NamespacedKey spent : expired(pdc.getKeys(), keys.namespace(), stamp -> readyAtOf(pdc, stamp), now)) {
            pdc.remove(spent);
        }
        pdc.set(key, PersistentDataType.LONG, CooldownTiers.readyAt(now, seconds));
        return true;
    }

    static List<NamespacedKey> expired(
            Iterable<NamespacedKey> held,
            String namespace,
            Function<NamespacedKey, @Nullable Long> readyAt,
            long nowMillis) {
        List<NamespacedKey> spent = new ArrayList<>();
        for (NamespacedKey key : held) {
            if (!key.getNamespace().equals(namespace) || !key.getKey().startsWith(KEY_PREFIX)) {
                continue;
            }
            Long end = readyAt.apply(key);
            if (end != null && end <= nowMillis) {
                spent.add(key);
            }
        }
        return spent;
    }

    private static @Nullable Long readyAtOf(PersistentDataContainer pdc, NamespacedKey key) {
        return pdc.has(key, PersistentDataType.LONG) ? pdc.get(key, PersistentDataType.LONG) : null;
    }
}
