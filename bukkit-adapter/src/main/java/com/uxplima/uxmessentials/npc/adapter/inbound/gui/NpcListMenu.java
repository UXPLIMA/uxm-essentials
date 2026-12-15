package com.uxplima.uxmessentials.npc.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.npc.adapter.NpcServices;
import com.uxplima.uxmessentials.npc.adapter.outbound.BukkitNpcSkins;
import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.npc.domain.NpcSkin;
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
public final class NpcListMenu {

    public static final String SPEC_ID = "npc-list";

    private static final String SPEC_RESOURCE = "modules/npc/gui/npc-list.conf";

    private final Menus menus;
    private final Scheduler scheduler;
    private final NpcRepository repository;
    private final NpcServices services;
    private final TextInput textInput;
    private final NpcEditorView editor;

    public NpcListMenu(
            Menus menus,
            Scheduler scheduler,
            NpcRepository repository,
            NpcServices services,
            TextInput textInput,
            NpcEditorView editor) {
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
        bindings.list("npc:list", ctx -> repository.all());
        MenuText.text(
                bindings,
                "npc_icon",
                ctx -> NpcTypeIcon.iconFor(npcOf(ctx).entityType()).name());
        MenuText.text(bindings, "npc_name", ctx -> npcOf(ctx).name().value());
        MenuText.text(
                bindings,
                "npc_type",
                ctx -> npcOf(ctx)
                        .entityType()
                        .toLowerCase(java.util.Locale.ROOT)
                        .replace('_', ' '));
        MenuText.text(
                bindings, "npc_world", ctx -> npcOf(ctx).location().world().name());
        MenuText.text(
                bindings,
                "npc_x",
                ctx -> Long.toString((long) Math.floor(npcOf(ctx).location().x())));
        MenuText.text(
                bindings,
                "npc_y",
                ctx -> Long.toString((long) Math.floor(npcOf(ctx).location().y())));
        MenuText.text(
                bindings,
                "npc_z",
                ctx -> Long.toString((long) Math.floor(npcOf(ctx).location().z())));
        bindings.action("npc:edit", this::edit);
        bindings.action("npc:create", this::create);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        menus.open(player, SPEC_ID, null);
    }

    private Npc npcOf(MenuContext ctx) {
        return ctx.entry(Npc.class);
    }

    private void edit(MenuActionContext ctx) {
        editor.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), ctx.entry(Npc.class));
    }

    private void create(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        textInput.prompt(
                player,
                InputRequest.of("npc.create-name", NpcMessageKey.NPC_GUI_LIST_CREATE_PROMPT.key()),
                text -> handleCreate(player, viewer, text),
                () -> open(player, viewer));
    }

    private void handleCreate(Player player, PlayerRef viewer, String text) {
        if (text.isBlank()) {
            open(player, viewer);
            return;
        }
        Position at = BukkitRefs.toPosition(Objects.requireNonNull(player.getLocation(), "location"));
        NpcName name = NpcName.of(text);
        NpcSkin skin = BukkitNpcSkins.of(player).orElse(null);
        scheduler.async(() -> {
            services.create().create(viewer, name, at, skin);
            scheduler.onEntity(viewer, () -> open(player, viewer));
        });
    }
}
