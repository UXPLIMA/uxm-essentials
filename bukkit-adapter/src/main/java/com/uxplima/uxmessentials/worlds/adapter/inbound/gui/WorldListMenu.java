package com.uxplima.uxmessentials.worlds.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.worlds.application.WorldTeleportService;
import com.uxplima.uxmessentials.worlds.application.port.WorldEngine;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.NetworkWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldEnvironment;
import com.uxplima.uxmessentials.worlds.domain.WorldsMessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldListMenu {

    public static final String SPEC_ID = "world-list";

    private static final String SPEC_RESOURCE = "modules/worlds/gui/world-list.conf";

    private final Menus menus;
    private final Scheduler scheduler;
    private final WorldRepository repository;
    private final WorldEngine engine;
    private final WorldTeleportService worldTeleport;
    private final WorldMainMenu mainMenu;
    private final WorldCreateMenu createMenu;
    private final Notifier notifier;
    private final Scope scope;

    public WorldListMenu(
            Menus menus,
            Scheduler scheduler,
            WorldRepository repository,
            WorldEngine engine,
            WorldTeleportService worldTeleport,
            WorldMainMenu mainMenu,
            WorldCreateMenu createMenu,
            Notifier notifier,
            Scope scope) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.worldTeleport = Objects.requireNonNull(worldTeleport, "worldTeleport");
        this.mainMenu = Objects.requireNonNull(mainMenu, "mainMenu");
        this.createMenu = Objects.requireNonNull(createMenu, "createMenu");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scope = Objects.requireNonNull(scope, "scope");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log, Messages messages) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(messages, "messages");
        bindings.list("worlds:list", ctx -> ctx.subject(WorldGrid.class).rows());
        MenuText.text(bindings, "world_icon", ctx -> envMaterial(rowOf(ctx).world()));
        MenuText.text(bindings, "world_name", ctx -> rowOf(ctx).world().name().value());
        MenuText.markup(
                bindings,
                "world_environment",
                ctx -> WorldValues.environment(
                        messages, ctx, environment(rowOf(ctx)).name()));
        MenuText.markup(
                bindings,
                "world_loaded",
                ctx -> WorldValues.yesNo(messages, ctx, rowOf(ctx).loaded()));
        MenuText.markup(
                bindings,
                "world_server",
                ctx -> WorldValues.server(messages, ctx, rowOf(ctx).server()));
        bindings.action("worlds:edit", this::edit);
        bindings.action("worlds:teleport", this::teleport);
        bindings.action("worlds:create", this::create);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, snapshot()));
    }

    private WorldGrid snapshot() {
        List<WorldRow> rows = new ArrayList<>();
        for (NetworkWorld world : repository.network()) {
            if (world.livesOn(scope.local())) {
                rows.add(new WorldRow(world.world(), engine.isLoaded(world.name()), scope.local(), true));
                continue;
            }
            Optional<String> server = world.knownServer();
            if (server.isPresent() && scope.showRemote()) {
                rows.add(new WorldRow(world.world(), false, server.get(), false));
            }
        }
        return new WorldGrid(rows);
    }

    private WorldRow rowOf(MenuContext ctx) {
        return ctx.entry(WorldRow.class);
    }

    private static WorldEnvironment environment(WorldRow row) {
        return row.world().spec().environment();
    }

    private void edit(MenuActionContext ctx) {
        WorldRow row = ctx.entry(WorldRow.class);
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        if (!row.here()) {
            notifier.send(
                    viewer,
                    WorldsMessageKey.WORLD_ON_OTHER_SERVER,
                    Map.of("world", row.world().name().value(), "server", row.server()));
            return;
        }
        mainMenu.open(ctx.player(), viewer, row.world().name());
    }

    private void teleport(MenuActionContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        WorldRow row = ctx.entry(WorldRow.class);
        ctx.player().closeInventory();
        scheduler.onGlobal(() -> {
            if (row.here()) {
                worldTeleport.forcedHere(viewer, viewer, row.world().name());
            } else {
                worldTeleport.forced(viewer, viewer, row.world().name(), Optional.of(row.server()));
            }
        });
    }

    private void create(MenuActionContext ctx) {
        createMenu.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()));
    }

    private static String envMaterial(ManagedWorld world) {
        return switch (world.spec().environment()) {
            case NETHER -> "NETHERRACK";
            case THE_END -> "END_STONE";
            case NORMAL -> "GRASS_BLOCK";
        };
    }

    public record Scope(String local, boolean showRemote) {

        public Scope {
            Objects.requireNonNull(local, "local");
        }
    }

    public record WorldGrid(List<WorldRow> rows) {

        public WorldGrid {
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }
    }

    public record WorldRow(ManagedWorld world, boolean loaded, String server, boolean here) {

        public WorldRow {
            Objects.requireNonNull(world, "world");
            Objects.requireNonNull(server, "server");
        }
    }
}
