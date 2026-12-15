package com.uxplima.uxmessentials.vanish.adapter.outbound;

import java.util.Objects;
import java.util.OptionalInt;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;
import com.uxplima.uxmessentials.vanish.domain.VanishLevels;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitVanishLevelResolver implements VanishLevelResolver {

    private static final String USE_BASE = EnforcementPermissions.VANISH_USE;
    private static final String SEE_BASE = EnforcementPermissions.VANISH_SEE;

    private static final int WILDCARD_PROBE = 1_000_000;

    private static final int WILDCARD_LEVEL = 100_000;

    @Override
    public VanishLevel useLevel(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return VanishLevel.of(resolve(who, USE_BASE, EnforcementPermissions.VANISH_USE_LEVEL, VanishLevel.MIN_LEVEL));
    }

    @Override
    public int seeLevel(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return resolve(who, SEE_BASE, EnforcementPermissions.VANISH_SEE_LEVEL, VanishLevels.NO_SEE_LEVEL);
    }

    private int resolve(PlayerRef who, String base, String levelPrefix, int noNodeDefault) {
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return noNodeDefault;
        }
        if (player.hasPermission(levelPrefix + WILDCARD_PROBE)) {
            return WILDCARD_LEVEL;
        }
        int numbered = highestNumberedLevel(player, levelPrefix);
        if (numbered > 0) {
            return numbered;
        }
        return player.hasPermission(base) ? VanishLevel.MIN_LEVEL : noNodeDefault;
    }

    private static int highestNumberedLevel(Player player, String prefix) {
        int best = 0;
        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            if (!info.getValue()) {
                continue;
            }
            String node = info.getPermission();
            if (!node.startsWith(prefix)) {
                continue;
            }
            OptionalInt level = positiveSuffix(node.substring(prefix.length()));
            if (level.isPresent()) {
                best = Math.max(best, level.getAsInt());
            }
        }
        return best;
    }

    private static OptionalInt positiveSuffix(@Nullable String tail) {
        if (tail == null || tail.isEmpty()) {
            return OptionalInt.empty();
        }
        for (int i = 0; i < tail.length(); i++) {
            if (!Character.isDigit(tail.charAt(i))) {
                return OptionalInt.empty();
            }
        }
        try {
            int value = Integer.parseInt(tail);
            return value > 0 ? OptionalInt.of(value) : OptionalInt.empty();
        } catch (NumberFormatException notAnInt) {
            return OptionalInt.empty();
        }
    }
}
