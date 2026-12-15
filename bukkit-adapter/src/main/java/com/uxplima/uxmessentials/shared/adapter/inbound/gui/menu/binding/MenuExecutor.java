package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.binding;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MenuExecutor {

    public static final String KEY = "executor";

    private MenuExecutor() {}

    public static Map<String, Object> attach(PlayerRef executor) {
        Objects.requireNonNull(executor, "executor");
        return Map.of(KEY, executor);
    }

    public static PlayerRef of(MenuContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        Object attached = ctx.passthrough().get(KEY);
        return attached instanceof PlayerRef executor ? executor : BukkitRefs.toRef(ctx.viewer());
    }
}
