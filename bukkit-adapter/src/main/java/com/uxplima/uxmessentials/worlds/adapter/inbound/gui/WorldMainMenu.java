package com.uxplima.uxmessentials.worlds.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.worlds.application.port.WorldEngine;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldEditorMessageKey;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.WorldSpec;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class WorldMainMenu {

    public static final String SPEC_ID = "world-main";

    private static final String SPEC_RESOURCE = "modules/worlds/gui/world-main.conf";
    private static final int ROWS = 3;

    private final Menus menus;
    private final Scheduler scheduler;
    private final WorldRepository repository;
    private final WorldEngine engine;
    private final BiConsumer<Player, PlayerRef> reopenList;

    private @Nullable WorldGridMenu gridMenu;

    private @Nullable WorldGenerationMenu generationMenu;
    private @Nullable BiConsumer<PlayerRef, WorldName> toggleLoad;

    public WorldMainMenu(
            Menus menus,
            Scheduler scheduler,
            WorldRepository repository,
            WorldEngine engine,
            BiConsumer<Player, PlayerRef> reopenList) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.reopenList = Objects.requireNonNull(reopenList, "reopenList");
    }

    public void bind(
            WorldGridMenu gridMenu, WorldGenerationMenu generationMenu, BiConsumer<PlayerRef, WorldName> toggle) {
        this.gridMenu = Objects.requireNonNull(gridMenu, "gridMenu");
        this.generationMenu = Objects.requireNonNull(generationMenu, "generationMenu");
        this.toggleLoad = Objects.requireNonNull(toggle, "toggle");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log, Messages messages) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(messages, "messages");
        registerPlaceholders(bindings, messages);
        bindings.action("worlds:editor-rules", ctx -> drillGrid(ctx, true));
        bindings.action("worlds:editor-access", ctx -> drillGrid(ctx, false));
        bindings.action("worlds:editor-generation", this::drillGeneration);
        bindings.action(
                "worlds:editor-main-back", ctx -> reopenList.accept(ctx.player(), BukkitRefs.toRef(ctx.viewer())));
        bindings.action("worlds:editor-toggle-load", this::toggle);
        menus.registerSpec(SPEC_ID, WorldEditorSpecs.load(SPEC_RESOURCE, ROWS, dataFolder, log));
    }

    private void registerPlaceholders(MenuBindings bindings, Messages messages) {
        MenuText.text(bindings, "world_main_name", ctx -> subject(ctx).world().value());
        MenuText.markup(
                bindings,
                "world_main_environment",
                ctx -> WorldValues.environment(messages, ctx, subject(ctx).environment()));
        MenuText.markup(
                bindings,
                "world_main_type",
                ctx -> WorldValues.type(messages, ctx, subject(ctx).type()));
        MenuText.markup(
                bindings,
                "world_main_loaded",
                ctx -> WorldValues.yesNo(messages, ctx, subject(ctx).loaded()));
        MenuText.text(
                bindings,
                "world_main_players",
                ctx -> String.valueOf(subject(ctx).players()));
        MenuText.text(bindings, "world_main_alias", ctx -> subject(ctx).alias());
        MenuText.text(
                bindings, "world_main_toggle_material", ctx -> subject(ctx).loaded() ? "LIME_DYE" : "GRAY_DYE");
        MenuText.text(
                bindings, "world_main_toggle_key", ctx -> toggleKey(subject(ctx).loaded()));
    }

    public void open(Player player, PlayerRef viewer, WorldName world) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(world, "world");
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, snapshot(world)));
    }

    private Subject snapshot(WorldName world) {
        Optional<ManagedWorld> managed = repository.find(world);
        WorldSpec spec = managed.map(ManagedWorld::spec).orElseGet(WorldSpec::normal);
        String alias = managed.flatMap(ManagedWorld::alias).orElse("-");
        return new Subject(
                world,
                spec.environment().name(),
                spec.worldType().name(),
                engine.isLoaded(world),
                engine.playerCount(world),
                alias);
    }

    private void drillGrid(MenuActionContext ctx, boolean rules) {
        if (gridMenu != null) {
            gridMenu.open(
                    ctx.player(), BukkitRefs.toRef(ctx.viewer()), subject(ctx).world(), rules);
        }
    }

    private void drillGeneration(MenuActionContext ctx) {
        if (generationMenu != null) {
            generationMenu.open(
                    ctx.player(), BukkitRefs.toRef(ctx.viewer()), subject(ctx).world());
        }
    }

    private void toggle(MenuActionContext ctx) {
        if (toggleLoad != null) {
            toggleLoad.accept(BukkitRefs.toRef(ctx.viewer()), subject(ctx).world());
        }
    }

    private static String toggleKey(boolean loaded) {
        return loaded ? WorldEditorMessageKey.NAV_UNLOAD.key() : WorldEditorMessageKey.NAV_LOAD.key();
    }

    private Subject subject(MenuContext ctx) {
        return ctx.subject(Subject.class);
    }

    private Subject subject(MenuActionContext ctx) {
        return ctx.subject(Subject.class);
    }

    public record Subject(WorldName world, String environment, String type, boolean loaded, int players, String alias) {

        public Subject {
            Objects.requireNonNull(world, "world");
            Objects.requireNonNull(environment, "environment");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(alias, "alias");
        }
    }
}
