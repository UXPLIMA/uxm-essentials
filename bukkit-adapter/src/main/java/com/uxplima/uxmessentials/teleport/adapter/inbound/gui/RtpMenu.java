package com.uxplima.uxmessentials.teleport.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.adapter.TeleportServices;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RtpMenu {

    public static final String SPEC_ID = "rtp";

    private static final String SPEC_RESOURCE = "modules/teleport/gui/rtp.conf";

    private final Menus menus;
    private final Scheduler scheduler;
    private final Messages messages;
    private final Server server;
    private final TeleportServices services;

    public RtpMenu(Menus menus, Scheduler scheduler, Messages messages, Server server, TeleportServices services) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.server = Objects.requireNonNull(server, "server");
        this.services = Objects.requireNonNull(services, "services");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list(
                "teleport:rtp-worlds", ctx -> ctx.subject(WorldLevel.class).rows());
        MenuText.text(bindings, "rtp_world_icon", ctx -> rowOf(ctx).icon());
        MenuText.markup(bindings, "rtp_world_name", ctx -> rowOf(ctx).name());
        bindings.action("teleport:rtp-world", this::clickWorld);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        scheduler.onEntity(
                BukkitRefs.toRef(viewer), () -> menus.open(viewer, SPEC_ID, level(BukkitRefs.toRef(viewer))));
    }

    private WorldRow rowOf(MenuContext ctx) {
        return ctx.entry(WorldRow.class);
    }

    private WorldLevel level(PlayerRef viewer) {
        List<WorldRow> rows = new ArrayList<>();
        for (World world : server.getWorlds()) {
            WorldRef ref = BukkitRefs.toRef(world);
            if (!services.rtpQueue().hasQueue(ref)) {
                continue;
            }
            rows.add(new WorldRow(
                    ref,
                    iconFor(world).name(),
                    messages.resolve(viewer, TeleportMessageKey.RTP_GUI_WORLD_NAME, Map.of("world", world.getName()))));
        }
        return new WorldLevel(rows);
    }

    private static Material iconFor(World world) {
        return switch (world.getEnvironment()) {
            case NETHER -> Material.NETHERRACK;
            case THE_END -> Material.END_STONE;
            default -> Material.GRASS_BLOCK;
        };
    }

    private void clickWorld(MenuActionContext ctx) {
        WorldRow row = ctx.entry(WorldRow.class);
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        scheduler.onEntity(viewer, () -> {
            services.notifier().send(viewer, TeleportMessageKey.RTP_SEARCHING);
            services.resolveRtp().background(viewer, row.world());
            ctx.player().closeInventory();
        });
    }

    public record WorldLevel(List<WorldRow> rows) {

        public WorldLevel {
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }
    }

    public record WorldRow(WorldRef world, String icon, String name) {

        public WorldRow {
            Objects.requireNonNull(world, "world");
            Objects.requireNonNull(icon, "icon");
            Objects.requireNonNull(name, "name");
        }
    }
}
