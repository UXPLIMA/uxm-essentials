package com.uxplima.uxmessentials.holograms.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.holograms.adapter.HologramServices;
import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramLine;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HologramListMenu {

    public static final String SPEC_ID = "hologram-list";

    private static final String SPEC_RESOURCE = "modules/holograms/gui/hologram-list.conf";

    private final Menus menus;
    private final Scheduler scheduler;
    private final HologramRepository repository;
    private final HologramServices services;
    private final TextInput textInput;
    private final HologramEditorView editor;

    public HologramListMenu(
            Menus menus,
            Scheduler scheduler,
            HologramRepository repository,
            HologramServices services,
            TextInput textInput,
            HologramEditorView editor) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.services = Objects.requireNonNull(services, "services");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.editor = Objects.requireNonNull(editor, "editor");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("holograms:list", ctx -> repository.all());
        MenuText.text(bindings, "hologram_name", ctx -> holoOf(ctx).name().value());
        MenuText.text(
                bindings, "hologram_lines", ctx -> Integer.toString(holoOf(ctx).lineCount()));
        MenuText.text(
                bindings,
                "hologram_world",
                ctx -> holoOf(ctx).location().world().name());
        MenuText.text(
                bindings,
                "hologram_x",
                ctx -> Long.toString((long) Math.floor(holoOf(ctx).location().x())));
        MenuText.text(
                bindings,
                "hologram_y",
                ctx -> Long.toString((long) Math.floor(holoOf(ctx).location().y())));
        MenuText.text(
                bindings,
                "hologram_z",
                ctx -> Long.toString((long) Math.floor(holoOf(ctx).location().z())));
        bindings.action("holograms:edit", this::edit);
        bindings.action("holograms:create", this::create);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        menus.open(viewer, SPEC_ID, null);
    }

    private Hologram holoOf(MenuContext ctx) {
        return ctx.entry(Hologram.class);
    }

    private void edit(MenuActionContext ctx) {
        editor.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), ctx.entry(Hologram.class));
    }

    private void create(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        textInput.prompt(
                player,
                InputRequest.of("hologram.create-name", HologramsMessageKey.HOLOGRAM_GUI_LIST_CREATE_PROMPT.key()),
                text -> handleCreate(player, viewer, text),
                () -> open(ctx.viewer()));
    }

    private void handleCreate(Player player, PlayerRef viewer, String text) {
        if (text.isBlank()) {
            open(player);
            return;
        }
        Position at = BukkitRefs.toPosition(Objects.requireNonNull(player.getLocation(), "location"));
        HologramName name = HologramName.of(text);
        scheduler.async(() -> {
            services.create().create(viewer, name, at, HologramLine.of(name.value()));
            scheduler.onEntity(viewer, () -> open(player));
        });
    }
}
