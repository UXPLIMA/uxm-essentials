package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PapiPlaceholders {

    private static final String PREFIX = "papi_";

    private PapiPlaceholders() {}

    public static void registerInto(MenuBindings bindings) {
        Objects.requireNonNull(bindings, "bindings");
        MenuText.markupFallback(bindings, PREFIX, PapiPlaceholders::resolve);
    }

    private static String resolve(String id, MenuContext ctx) {
        if (!PlaceholderApiSupport.isPresent()) {
            return "";
        }
        Player player = Bukkit.getPlayer(ctx.viewer().getUniqueId());
        if (player == null) {
            return "";
        }
        return PlaceholderApiSupport.markupBridge(player.getUniqueId())
                .apply("%" + id.substring(PREFIX.length()) + "%");
    }
}
