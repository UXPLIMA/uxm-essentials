package com.uxplima.uxmessentials.worlds.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.worlds.application.SetWorldProperty;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.CycleAction;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldEditorMessageKey;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.WorldProperties;
import com.uxplima.uxmessentials.worlds.domain.WorldProperty;
import com.uxplima.uxmessentials.worlds.domain.WorldPropertyCycle;
import com.uxplima.uxmessentials.worlds.domain.WorldSettings;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.ClickKind;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class WorldGridMenu {

    public static final String SPEC_ID = "world-grid";

    private static final String SPEC_RESOURCE = "modules/worlds/gui/world-grid.conf";
    private static final int ROWS = 6;

    static final List<WorldProperty<?>> RULES_PROPERTIES = List.of(
            WorldProperties.PVP,
            WorldProperties.DIFFICULTY,
            WorldProperties.FORCE_GAMEMODE,
            WorldProperties.SPAWN_ANIMALS,
            WorldProperties.SPAWN_MONSTERS,
            WorldProperties.TIME,
            WorldProperties.WEATHER);

    static final List<WorldProperty<?>> ACCESS_PROPERTIES = List.of(
            WorldProperties.ACCESS_RESTRICTED,
            WorldProperties.PLAYER_LIMIT,
            WorldProperties.ENTRY_FEE,
            WorldProperties.PORTAL_NETHER_LINK,
            WorldProperties.PORTAL_END_LINK);

    private final Menus menus;
    private final Scheduler scheduler;
    private final WorldRepository repository;
    private final SetWorldProperty setProperty;

    private @Nullable WorldMainMenu mainMenu;

    public WorldGridMenu(Menus menus, Scheduler scheduler, WorldRepository repository, SetWorldProperty setProperty) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.setProperty = Objects.requireNonNull(setProperty, "setProperty");
    }

    public void bind(WorldMainMenu mainMenu) {
        this.mainMenu = Objects.requireNonNull(mainMenu, "mainMenu");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log, Messages messages) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("worlds:grid", ctx -> subject(ctx).rows());
        MenuText.text(bindings, "world_grid_world", ctx -> subject(ctx).world().value());
        MenuText.text(
                bindings, "world_grid_title_key", ctx -> titleKey(subject(ctx).rules()));
        MenuText.text(bindings, "world_grid_material", ctx -> row(ctx).material());
        MenuText.text(bindings, "world_grid_label_key", ctx -> row(ctx).labelKey());
        MenuText.markup(bindings, "world_grid_value", ctx -> WorldValues.rule(messages, ctx, row(ctx).value()));
        bindings.action("worlds:grid-cycle-next", ctx -> cycle(ctx, CycleAction.FORWARD));
        bindings.action("worlds:grid-cycle-prev", ctx -> cycle(ctx, CycleAction.BACKWARD));
        bindings.action("worlds:grid-cycle-clear", ctx -> cycle(ctx, CycleAction.CLEAR));
        bindings.action("worlds:grid-back", this::back);
        menus.registerSpec(SPEC_ID, WorldEditorSpecs.load(SPEC_RESOURCE, ROWS, dataFolder, log));
    }

    public void open(Player player, PlayerRef viewer, WorldName world, boolean rules) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(world, "world");
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, snapshot(world, rules)));
    }

    private GridSubject snapshot(WorldName world, boolean rules) {
        WorldSettings settings =
                repository.find(world).map(ManagedWorld::settings).orElse(WorldSettings.defaults());
        List<GridRow> rows = new ArrayList<>();
        for (WorldProperty<?> property : properties(rules)) {
            rows.add(rowOf(property, encode(settings, property)));
        }
        return new GridSubject(world, rules, List.copyOf(rows));
    }

    private void cycle(MenuActionContext ctx, CycleAction action) {
        GridSubject subject = subject(ctx);
        GridRow clicked = row(ctx);
        WorldProperty<?> property = clicked.property();
        String next =
                WorldPropertyCycle.next(property, clicked.value(), effective(action, ctx.clickKind()), worldNames());
        if (!next.equals(clicked.value())) {
            setProperty.set(BukkitRefs.toRef(ctx.viewer()), subject.world(), property.key(), next);
        }
        menus.open(ctx.viewer(), SPEC_ID, subject.withValue(property.key(), next));
    }

    private void back(MenuActionContext ctx) {
        if (mainMenu != null) {
            mainMenu.open(
                    ctx.player(), BukkitRefs.toRef(ctx.viewer()), subject(ctx).world());
        }
    }

    private List<String> worldNames() {
        return repository.all().stream().map(world -> world.name().value()).toList();
    }

    private static CycleAction effective(CycleAction requested, ClickKind clickKind) {
        if (clickKind == ClickKind.SHIFT_LEFT || clickKind == ClickKind.SHIFT_RIGHT) {
            return CycleAction.CLEAR;
        }
        return requested;
    }

    private static List<WorldProperty<?>> properties(boolean rules) {
        return rules ? RULES_PROPERTIES : ACCESS_PROPERTIES;
    }

    private static <T> String encode(WorldSettings settings, WorldProperty<T> property) {
        return property.encode(settings.get(property));
    }

    private static GridRow rowOf(WorldProperty<?> property, String value) {
        return new GridRow(property, materialFor(property), labelKey(property), value);
    }

    private static String titleKey(boolean rules) {
        return rules ? WorldEditorMessageKey.RULES_TITLE.key() : WorldEditorMessageKey.ACCESS_TITLE.key();
    }

    private static String labelKey(WorldProperty<?> property) {
        return switch (property.key()) {
            case "pvp" -> WorldEditorMessageKey.PROP_PVP.key();
            case "difficulty" -> WorldEditorMessageKey.PROP_DIFFICULTY.key();
            case "force-gamemode" -> WorldEditorMessageKey.PROP_FORCE_GAMEMODE.key();
            case "spawn-animals" -> WorldEditorMessageKey.PROP_SPAWN_ANIMALS.key();
            case "spawn-monsters" -> WorldEditorMessageKey.PROP_SPAWN_MONSTERS.key();
            case "time" -> WorldEditorMessageKey.PROP_TIME.key();
            case "weather" -> WorldEditorMessageKey.PROP_WEATHER.key();
            case "access-restricted" -> WorldEditorMessageKey.PROP_ACCESS_RESTRICTED.key();
            case "player-limit" -> WorldEditorMessageKey.PROP_PLAYER_LIMIT.key();
            case "entry-fee" -> WorldEditorMessageKey.PROP_ENTRY_FEE.key();
            case "portal-nether-link" -> WorldEditorMessageKey.PROP_PORTAL_NETHER_LINK.key();
            case "portal-end-link" -> WorldEditorMessageKey.PROP_PORTAL_END_LINK.key();
            default -> throw new IllegalStateException("no label for " + property.key());
        };
    }

    private static String materialFor(WorldProperty<?> property) {
        return switch (property.key()) {
            case "pvp" -> "DIAMOND_SWORD";
            case "difficulty" -> "ZOMBIE_HEAD";
            case "force-gamemode" -> "COMMAND_BLOCK";
            case "spawn-animals" -> "EGG";
            case "spawn-monsters" -> "ROTTEN_FLESH";
            case "time" -> "CLOCK";
            case "weather" -> "WATER_BUCKET";
            case "access-restricted" -> "IRON_DOOR";
            case "player-limit" -> "PLAYER_HEAD";
            case "entry-fee" -> "GOLD_INGOT";
            case "portal-nether-link", "portal-end-link" -> "OBSIDIAN";
            default -> "PAPER";
        };
    }

    private GridSubject subject(MenuContext ctx) {
        return ctx.subject(GridSubject.class);
    }

    private GridSubject subject(MenuActionContext ctx) {
        return ctx.subject(GridSubject.class);
    }

    private GridRow row(MenuContext ctx) {
        return ctx.entry(GridRow.class);
    }

    private GridRow row(MenuActionContext ctx) {
        return ctx.entry(GridRow.class);
    }

    public record GridSubject(WorldName world, boolean rules, List<GridRow> rows) {

        public GridSubject {
            Objects.requireNonNull(world, "world");
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }

        GridSubject withValue(String propKey, String value) {
            List<GridRow> updated = new ArrayList<>(rows.size());
            for (GridRow row : rows) {
                updated.add(row.property().key().equals(propKey) ? row.withValue(value) : row);
            }
            return new GridSubject(world, rules, updated);
        }
    }

    public record GridRow(WorldProperty<?> property, String material, String labelKey, String value) {

        public GridRow {
            Objects.requireNonNull(property, "property");
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(labelKey, "labelKey");
            Objects.requireNonNull(value, "value");
        }

        GridRow withValue(String newValue) {
            return new GridRow(property, material, labelKey, newValue);
        }
    }
}
