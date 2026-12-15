package com.uxplima.uxmessentials.worlds.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.worlds.application.CreateWorld;
import com.uxplima.uxmessentials.worlds.domain.BuiltInGenerators;
import com.uxplima.uxmessentials.worlds.domain.WorldDefaults;
import com.uxplima.uxmessentials.worlds.domain.WorldEditorMessageKey;
import com.uxplima.uxmessentials.worlds.domain.WorldEnvironment;
import com.uxplima.uxmessentials.worlds.domain.WorldGenType;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.WorldsMessageKey;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class WorldCreateMenu {

    public static final String SPEC_ID = "world-create";

    private static final String SPEC_RESOURCE = "modules/worlds/gui/world-create.conf";
    private static final int ROWS = 3;

    private static final String NAME_INPUT_KEY = "world.create-name";
    private static final String SEED_INPUT_KEY = "world.create-seed";

    private static final String NAME_UNSET = "(not set)";
    private static final String SEED_RANDOM = "(random)";
    private static final String GENERATOR_VANILLA = "vanilla";

    private final Menus menus;
    private final Scheduler scheduler;
    private final CreateWorld createWorld;
    private final Supplier<WorldDefaults> defaults;
    private final Notifier notifier;
    private final TextInput textInput;
    private final BiConsumer<Player, PlayerRef> reopenList;

    public WorldCreateMenu(
            Menus menus,
            Scheduler scheduler,
            CreateWorld createWorld,
            Supplier<WorldDefaults> defaults,
            Notifier notifier,
            TextInput textInput,
            BiConsumer<Player, PlayerRef> reopenList) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.createWorld = Objects.requireNonNull(createWorld, "createWorld");
        this.defaults = Objects.requireNonNull(defaults, "defaults");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.reopenList = Objects.requireNonNull(reopenList, "reopenList");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.text(
                bindings,
                "world_create_name",
                ctx -> draft(ctx).hasName() ? draft(ctx).name() : NAME_UNSET);
        MenuText.text(
                bindings,
                "world_create_environment",
                ctx -> draft(ctx).environment().name());
        MenuText.text(
                bindings, "world_create_type", ctx -> draft(ctx).worldType().name());
        MenuText.text(
                bindings,
                "world_create_generator",
                ctx -> draft(ctx).generatorId().orElse(GENERATOR_VANILLA));
        MenuText.text(
                bindings,
                "world_create_seed",
                ctx -> draft(ctx).seed().map(String::valueOf).orElse(SEED_RANDOM));
        bindings.action("worlds:create-name", this::promptName);
        bindings.action("worlds:create-seed", this::promptSeed);
        bindings.action("worlds:create-environment-next", ctx -> cycleEnvironment(ctx, false));
        bindings.action("worlds:create-environment-prev", ctx -> cycleEnvironment(ctx, true));
        bindings.action("worlds:create-type-next", ctx -> cycleType(ctx, false));
        bindings.action("worlds:create-type-prev", ctx -> cycleType(ctx, true));
        bindings.action("worlds:create-generator-next", ctx -> cycleGenerator(ctx, false));
        bindings.action("worlds:create-generator-prev", ctx -> cycleGenerator(ctx, true));
        bindings.action("worlds:create-confirm", this::create);
        bindings.action("worlds:create-back", ctx -> reopenList.accept(ctx.player(), BukkitRefs.toRef(ctx.viewer())));
        menus.registerSpec(SPEC_ID, WorldEditorSpecs.load(SPEC_RESOURCE, ROWS, dataFolder, log));
    }

    public void open(Player player, PlayerRef viewer) {
        open(player, viewer, WorldCreateDraft.from(defaults.get()));
    }

    public void open(Player player, PlayerRef viewer, WorldCreateDraft draft) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(draft, "draft");
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, draft));
    }

    private void cycleEnvironment(MenuActionContext ctx, boolean backward) {
        WorldCreateDraft draft = draft(ctx);
        open(
                ctx.player(),
                BukkitRefs.toRef(ctx.viewer()),
                draft.withEnvironment(cycle(WorldEnvironment.values(), draft.environment(), backward)));
    }

    private void cycleType(MenuActionContext ctx, boolean backward) {
        WorldCreateDraft draft = draft(ctx);
        open(
                ctx.player(),
                BukkitRefs.toRef(ctx.viewer()),
                draft.withWorldType(cycle(WorldGenType.values(), draft.worldType(), backward)));
    }

    private void cycleGenerator(MenuActionContext ctx, boolean backward) {
        WorldCreateDraft draft = draft(ctx);
        open(
                ctx.player(),
                BukkitRefs.toRef(ctx.viewer()),
                draft.withGenerator(nextGenerator(draft.generator(), backward)));
    }

    private void promptName(MenuActionContext ctx) {
        WorldCreateDraft draft = draft(ctx);
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        InputRequest request = InputRequest.of(NAME_INPUT_KEY, WorldEditorMessageKey.CREATE_NAME_PROMPT.key());
        textInput.prompt(
                player, request, line -> applyName(player, viewer, draft, line), () -> open(player, viewer, draft));
    }

    void applyName(Player player, PlayerRef viewer, WorldCreateDraft draft, String line) {
        String trimmed = line.trim();
        try {
            WorldName.of(trimmed);
            open(player, viewer, draft.withName(trimmed));
        } catch (IllegalArgumentException invalid) {
            notifier.send(viewer, WorldsMessageKey.WORLD_NAME_INVALID, Map.of("world", trimmed));
            open(player, viewer, draft);
        }
    }

    private void promptSeed(MenuActionContext ctx) {
        WorldCreateDraft draft = draft(ctx);
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        InputRequest request = InputRequest.of(SEED_INPUT_KEY, WorldEditorMessageKey.CREATE_SEED_PROMPT.key());
        textInput.prompt(
                player, request, line -> applySeed(player, viewer, draft, line), () -> open(player, viewer, draft));
    }

    void applySeed(Player player, PlayerRef viewer, WorldCreateDraft draft, String line) {
        String trimmed = line.trim();
        if (trimmed.isEmpty()) {
            open(player, viewer, draft.withSeed(Optional.empty()));
            return;
        }
        try {
            open(player, viewer, draft.withSeed(Optional.of(Long.parseLong(trimmed))));
        } catch (NumberFormatException invalid) {
            notifier.send(viewer, WorldEditorMessageKey.CREATE_SEED_INVALID, Map.of("value", trimmed));
            open(player, viewer, draft);
        }
    }

    private void create(MenuActionContext ctx) {
        WorldCreateDraft draft = draft(ctx);
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        if (!draft.hasName()) {
            notifier.send(viewer, WorldEditorMessageKey.CREATE_NAME_REQUIRED, Map.of());
            open(player, viewer, draft);
            return;
        }
        WorldName name;
        try {
            name = WorldName.of(draft.name());
        } catch (IllegalArgumentException invalid) {
            notifier.send(viewer, WorldsMessageKey.WORLD_NAME_INVALID, Map.of("world", draft.name()));
            open(player, viewer, draft);
            return;
        }
        notifier.send(viewer, WorldsMessageKey.WORLD_CREATING, Map.of("world", name.value()));
        scheduler.onGlobal(() -> {
            createWorld.create(viewer, name, draft.toOptions(), true);
            reopenList.accept(player, viewer);
        });
    }

    private static @Nullable String nextGenerator(@Nullable String current, boolean backward) {
        List<String> order = Arrays.asList(null, BuiltInGenerators.VOID, BuiltInGenerators.FLAT);
        int step = backward ? -1 : 1;
        int next = Math.floorMod(order.indexOf(current) + step, order.size());
        return order.get(next);
    }

    private static <E extends Enum<E>> E cycle(E[] values, E current, boolean backward) {
        List<E> order = Arrays.asList(values);
        int step = backward ? -1 : 1;
        int next = Math.floorMod(order.indexOf(current) + step, order.size());
        return order.get(next);
    }

    private WorldCreateDraft draft(MenuContext ctx) {
        return ctx.subject(WorldCreateDraft.class);
    }

    private WorldCreateDraft draft(MenuActionContext ctx) {
        return ctx.subject(WorldCreateDraft.class);
    }
}
