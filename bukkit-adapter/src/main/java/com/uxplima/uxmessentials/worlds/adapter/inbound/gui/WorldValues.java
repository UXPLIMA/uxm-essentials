package com.uxplima.uxmessentials.worlds.adapter.inbound.gui;

import java.util.Map;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.worlds.domain.NetworkWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldEditorMessageKey;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class WorldValues {

    private WorldValues() {}

    static String yesNo(Messages messages, MenuContext ctx, boolean value) {
        return messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                value ? WorldEditorMessageKey.VALUE_YES : WorldEditorMessageKey.VALUE_NO,
                Map.of());
    }

    static String environment(Messages messages, MenuContext ctx, String raw) {
        WorldEditorMessageKey key =
                switch (raw.strip().toUpperCase(java.util.Locale.ROOT)) {
                    case "NORMAL", "OVERWORLD" -> WorldEditorMessageKey.VALUE_ENVIRONMENT_NORMAL;
                    case "NETHER" -> WorldEditorMessageKey.VALUE_ENVIRONMENT_NETHER;
                    case "THE_END", "END" -> WorldEditorMessageKey.VALUE_ENVIRONMENT_THE_END;
                    default -> null;
                };
        return key == null ? StyledText.escape(raw) : messages.resolve(BukkitRefs.toRef(ctx.viewer()), key, Map.of());
    }

    static String rule(Messages messages, MenuContext ctx, String raw) {
        WorldEditorMessageKey key =
                switch (raw.strip().toLowerCase(java.util.Locale.ROOT)) {
                    case "true" -> WorldEditorMessageKey.VALUE_YES;
                    case "false" -> WorldEditorMessageKey.VALUE_NO;
                    default -> null;
                };
        return key == null ? StyledText.escape(raw) : messages.resolve(BukkitRefs.toRef(ctx.viewer()), key, Map.of());
    }

    static String type(Messages messages, MenuContext ctx, String raw) {
        WorldEditorMessageKey key =
                switch (raw.strip().toUpperCase(java.util.Locale.ROOT)) {
                    case "NORMAL" -> WorldEditorMessageKey.VALUE_TYPE_NORMAL;
                    case "FLAT" -> WorldEditorMessageKey.VALUE_TYPE_FLAT;
                    case "LARGE_BIOMES" -> WorldEditorMessageKey.VALUE_TYPE_LARGE_BIOMES;
                    case "AMPLIFIED" -> WorldEditorMessageKey.VALUE_TYPE_AMPLIFIED;
                    default -> null;
                };
        return key == null ? StyledText.escape(raw) : messages.resolve(BukkitRefs.toRef(ctx.viewer()), key, Map.of());
    }

    static String server(Messages messages, MenuContext ctx, String server) {
        if (!server.equals(NetworkWorld.UNSCOPED)) {
            return StyledText.escape(server);
        }
        return messages.resolve(BukkitRefs.toRef(ctx.viewer()), WorldEditorMessageKey.VALUE_ALL_SERVERS, Map.of());
    }
}
