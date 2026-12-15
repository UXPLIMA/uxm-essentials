package com.uxplima.uxmessentials.worlds.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.GeneratorRef;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.WorldSpec;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class WorldGenerationMenu {

    public static final String SPEC_ID = "world-generation";

    private static final String SPEC_RESOURCE = "modules/worlds/gui/world-generation.conf";
    private static final int ROWS = 3;
    private static final String NONE_SEED = "(random)";
    private static final String VANILLA = "vanilla";

    private final Menus menus;
    private final Scheduler scheduler;
    private final WorldRepository repository;

    private @Nullable WorldMainMenu mainMenu;

    public WorldGenerationMenu(Menus menus, Scheduler scheduler, WorldRepository repository) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public void bind(WorldMainMenu mainMenu) {
        this.mainMenu = Objects.requireNonNull(mainMenu, "mainMenu");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log, Messages messages) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.text(bindings, "world_gen_world", ctx -> subject(ctx).world().value());
        MenuText.markup(
                bindings,
                "world_gen_environment",
                ctx -> WorldValues.environment(messages, ctx, subject(ctx).environment()));
        MenuText.markup(
                bindings,
                "world_gen_type",
                ctx -> WorldValues.type(messages, ctx, subject(ctx).type()));
        MenuText.text(bindings, "world_gen_seed", ctx -> subject(ctx).seed());
        MenuText.text(bindings, "world_gen_generator", ctx -> subject(ctx).generator());
        bindings.action("worlds:editor-generation-back", this::back);
        menus.registerSpec(SPEC_ID, WorldEditorSpecs.load(SPEC_RESOURCE, ROWS, dataFolder, log));
    }

    public void open(Player player, PlayerRef viewer, WorldName world) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(world, "world");
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, snapshot(world)));
    }

    private Subject snapshot(WorldName world) {
        WorldSpec spec = repository.find(world).map(ManagedWorld::spec).orElseGet(WorldSpec::normal);
        String seed = spec.seed().map(String::valueOf).orElse(NONE_SEED);
        String generator = spec.generator().map(GeneratorRef::value).orElse(VANILLA);
        return new Subject(world, spec.environment().name(), spec.worldType().name(), seed, generator);
    }

    private void back(MenuActionContext ctx) {
        if (mainMenu != null) {
            mainMenu.open(
                    ctx.player(), BukkitRefs.toRef(ctx.viewer()), subject(ctx).world());
        }
    }

    private Subject subject(MenuContext ctx) {
        return ctx.subject(Subject.class);
    }

    private Subject subject(MenuActionContext ctx) {
        return ctx.subject(Subject.class);
    }

    public record Subject(WorldName world, String environment, String type, String seed, String generator) {

        public Subject {
            Objects.requireNonNull(world, "world");
            Objects.requireNonNull(environment, "environment");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(seed, "seed");
            Objects.requireNonNull(generator, "generator");
        }
    }
}
