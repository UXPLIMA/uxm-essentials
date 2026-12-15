package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.meta.PlayerMeta;
import com.uxplima.uxmessentials.shared.application.port.PlayerDataStore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.eval.Expressions;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerDataPlaceholders {

    private static final String DATA_VALUE = "data_value_";

    private static final String DATA_NUMBER = "data_number_";

    private static final String META_VALUE = "meta_value_";

    private PlayerDataPlaceholders() {}

    public static void register(MenuBindings bindings, PlayerDataStore playerData, PlayerMeta playerMeta) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(playerData, "playerData");
        Objects.requireNonNull(playerMeta, "playerMeta");
        bindings.placeholders()
                .fallback(PlayerDataPlaceholders::claims, (id, ctx) -> resolve(id, ctx, playerData, playerMeta));
    }

    private static boolean claims(String id) {
        return id.startsWith(DATA_VALUE) || id.startsWith(DATA_NUMBER) || id.startsWith(META_VALUE);
    }

    private static String resolve(String id, MenuContext ctx, PlayerDataStore playerData, PlayerMeta playerMeta) {
        if (id.startsWith(DATA_VALUE)) {
            return playerData
                    .get(ctx.viewer().getUniqueId(), id.substring(DATA_VALUE.length()))
                    .orElse("");
        }
        if (id.startsWith(DATA_NUMBER)) {
            double value = playerData.number(ctx.viewer().getUniqueId(), id.substring(DATA_NUMBER.length()), 0);
            return Expressions.format(value);
        }
        if (id.startsWith(META_VALUE)) {
            return metaValue(ctx, id.substring(META_VALUE.length()), playerMeta);
        }
        return "";
    }

    private static String metaValue(MenuContext ctx, String key, PlayerMeta playerMeta) {
        Player player = Bukkit.getPlayer(ctx.viewer().getUniqueId());
        if (player == null) {
            return "";
        }
        return playerMeta.get(player, key).orElse("");
    }
}
