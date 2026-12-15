package com.uxplima.uxmessentials.itemworld.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EntityCountMenu {

    public static final String GRID_SPEC_ID = "itemworld-entitycount";

    public static final String EMPTY_SPEC_ID = "itemworld-entitycount-empty";

    private static final String GRID_RESOURCE = "modules/itemworld/gui/itemworld-entitycount.conf";
    private static final String EMPTY_RESOURCE = "modules/itemworld/gui/itemworld-entitycount-empty.conf";

    private final Menus menus;

    public EntityCountMenu(Menus menus) {
        this.menus = Objects.requireNonNull(menus, "menus");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("itemworld:entity-tally", this::entries);
        MenuText.text(bindings, "entity_icon", ctx -> entry(ctx).iconMaterial());
        MenuText.text(bindings, "entity_type", ctx -> entry(ctx).typeKey());
        MenuText.text(bindings, "entity_count", ctx -> String.valueOf(entry(ctx).count()));
        MenuText.text(
                bindings, "entity_radius", ctx -> String.valueOf(subject(ctx).radius()));
        menus.registerSpec(GRID_SPEC_ID, MenuSpecs.loadOrBundled(GRID_RESOURCE, dataFolder, 6, EngineLog.of(log)));
        menus.registerSpec(EMPTY_SPEC_ID, MenuSpecs.loadOrBundled(EMPTY_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer, List<Tally> tally, int scanRadius) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(tally, "tally");
        if (tally.isEmpty()) {
            menus.open(viewer, EMPTY_SPEC_ID, null);
            return;
        }
        menus.open(viewer, GRID_SPEC_ID, new TallyView(tally, scanRadius));
    }

    private List<Tally> entries(MenuContext ctx) {
        return subject(ctx).entries();
    }

    private TallyView subject(MenuContext ctx) {
        return ctx.subject(TallyView.class);
    }

    private Tally entry(MenuContext ctx) {
        return ctx.entry(Tally.class);
    }

    public record TallyView(List<Tally> entries, int radius) {

        public TallyView {
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
        }
    }

    public record Tally(String typeKey, int count, String iconMaterial) {

        public Tally {
            Objects.requireNonNull(typeKey, "typeKey");
            Objects.requireNonNull(iconMaterial, "iconMaterial");
        }
    }
}
