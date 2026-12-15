package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import com.google.common.base.Splitter;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ServerConnector;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;

public final class MovementActions {

    private MovementActions() {}

    public static void register(MenuBindings bindings, ServerConnector connector, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(connector, "connector");
        Objects.requireNonNull(log, "log");
        Consumer<MenuActionContext> teleport = safe("teleport", log, ctx -> teleport(ctx, log));
        bindings.action("teleport", teleport);
        bindings.action("tp", teleport);
        Consumer<MenuActionContext> connect = safe("connect", log, ctx -> connect(ctx, connector));
        bindings.action("connect", connect);
        bindings.action("server", connect);
    }

    private static Consumer<MenuActionContext> safe(String action, Logger log, Consumer<MenuActionContext> body) {
        return ctx -> {
            try {
                body.accept(ctx);
            } catch (RuntimeException failure) {
                log.warn("event=menu_movement_action_failed action={} value={}", action, ctx.arg());
            }
        };
    }

    private static void teleport(MenuActionContext ctx, Logger log) {
        Optional<ParsedTeleport> parsed = ParsedTeleport.parse(ctx.arg());
        if (parsed.isEmpty()) {
            log.warn("event=menu_teleport_skipped reason=malformed_destination value={}", ctx.arg());
            return;
        }
        ParsedTeleport dest = parsed.get();
        World world = Bukkit.getWorld(dest.world());
        if (world == null) {
            log.warn("event=menu_teleport_skipped reason=unknown_world world={}", dest.world());
            return;
        }
        Location target = new Location(world, dest.x(), dest.y(), dest.z(), dest.yaw(), dest.pitch());
        var ignored = ctx.player().teleportAsync(target);
    }

    private static void connect(MenuActionContext ctx, ServerConnector connector) {
        String server = ctx.arg().strip();
        if (server.isBlank()) {
            return;
        }
        connector.connect(ctx.player(), server);
    }

    public record ParsedTeleport(String world, double x, double y, double z, float yaw, float pitch) {

        private static final int REQUIRED_TOKENS = 4;

        public static Optional<ParsedTeleport> parse(String value) {
            Objects.requireNonNull(value, "value");
            List<String> tokens = Splitter.onPattern("\\s+").omitEmptyStrings().splitToList(value.strip());
            if (tokens.size() < REQUIRED_TOKENS) {
                return Optional.empty();
            }
            try {
                double x = Double.parseDouble(tokens.get(1));
                double y = Double.parseDouble(tokens.get(2));
                double z = Double.parseDouble(tokens.get(3));
                float yaw = tokens.size() > 4 ? Float.parseFloat(tokens.get(4)) : 0f;
                float pitch = tokens.size() > 5 ? Float.parseFloat(tokens.get(5)) : 0f;
                return Optional.of(new ParsedTeleport(tokens.get(0), x, y, z, yaw, pitch));
            } catch (NumberFormatException malformed) {
                return Optional.empty();
            }
        }
    }
}
