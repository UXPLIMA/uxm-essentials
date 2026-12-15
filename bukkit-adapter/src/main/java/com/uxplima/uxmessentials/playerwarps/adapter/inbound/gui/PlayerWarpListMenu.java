package com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerwarps.application.SetPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.IconSpec;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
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
public final class PlayerWarpListMenu {

    public static final String MANAGE_PERMISSION = DestinationPermissions.PWARP_GUI;

    public static final String SPEC_ID = "playerwarp-list";

    private static final String SPEC_RESOURCE = "modules/playerwarps/gui/playerwarp-list.conf";

    private static final Material FALLBACK_ICON = Material.ENDER_PEARL;

    private final Menus menus;
    private final Scheduler scheduler;
    private final Permissions permissions;
    private final Messages messages;
    private final PlayerWarpRepository repository;
    private final SetPlayerWarp setPlayerWarp;
    private final TextInput textInput;
    private final PlayerWarpEditorView editor;

    public PlayerWarpListMenu(
            Menus menus,
            Scheduler scheduler,
            Permissions permissions,
            Messages messages,
            PlayerWarpRepository repository,
            SetPlayerWarp setPlayerWarp,
            TextInput textInput,
            PlayerWarpEditorView editor) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.setPlayerWarp = Objects.requireNonNull(setPlayerWarp, "setPlayerWarp");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.editor = Objects.requireNonNull(editor, "editor");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("playerwarps:list", this::warps);
        MenuText.text(bindings, "pwarp_icon", ctx -> iconMaterial(warpOf(ctx)).name());
        MenuText.text(bindings, "pwarp_name", ctx -> warpOf(ctx).name().value());
        MenuText.text(bindings, "pwarp_owner", ctx -> ownedOf(ctx).owner().name());
        MenuText.text(
                bindings, "pwarp_world", ctx -> warpOf(ctx).location().world().name());
        MenuText.text(
                bindings,
                "pwarp_x",
                ctx -> Long.toString((long) Math.floor(warpOf(ctx).location().x())));
        MenuText.text(
                bindings,
                "pwarp_y",
                ctx -> Long.toString((long) Math.floor(warpOf(ctx).location().y())));
        MenuText.text(
                bindings,
                "pwarp_z",
                ctx -> Long.toString((long) Math.floor(warpOf(ctx).location().z())));
        MenuText.markup(bindings, "pwarp_visibility", this::visibilityWord);
        bindings.action("playerwarps:edit", this::edit);
        bindings.action("playerwarps:create", this::create);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        boolean managesAll = permissions.has(viewer, MANAGE_PERMISSION);
        menus.open(player, SPEC_ID, new PlayerWarpScope(managesAll));
    }

    private List<OwnedWarp> warps(MenuContext ctx) {
        boolean managesAll = ctx.subject(PlayerWarpScope.class).managesAll();
        List<PlayerWarp> warps = managesAll ? repository.all() : repository.ownedBy(BukkitRefs.toRef(ctx.viewer()));
        return warps.stream().map(warp -> new OwnedWarp(warp.owner(), warp)).toList();
    }

    private OwnedWarp ownedOf(MenuContext ctx) {
        return ctx.entry(OwnedWarp.class);
    }

    private PlayerWarp warpOf(MenuContext ctx) {
        return ownedOf(ctx).warp();
    }

    private Material iconMaterial(PlayerWarp warp) {
        return warp.icon().map(IconSpec::value).map(this::matchOrFallback).orElse(FALLBACK_ICON);
    }

    private Material matchOrFallback(String raw) {
        Material matched = Material.matchMaterial(raw);
        return matched != null ? matched : FALLBACK_ICON;
    }

    private String visibilityWord(MenuContext ctx) {
        boolean isPublic = warpOf(ctx).access() == WarpAccess.PUBLIC;
        return messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                isPublic ? PlayerwarpsMessageKey.PWARP_GUI_VALUE_PUBLIC : PlayerwarpsMessageKey.PWARP_GUI_VALUE_PRIVATE,
                Map.of());
    }

    private void edit(MenuActionContext ctx) {
        editor.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), ctx.entry(OwnedWarp.class));
    }

    private void create(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        textInput.prompt(
                player,
                InputRequest.of("playerwarp.create-name", PlayerwarpsMessageKey.PWARP_GUI_LIST_CREATE_PROMPT.key()),
                text -> handleCreate(player, viewer, text),
                () -> open(player, viewer));
    }

    private void handleCreate(Player player, PlayerRef viewer, String text) {
        if (text.isBlank()) {
            open(player, viewer);
            return;
        }
        Position at = BukkitRefs.toPosition(Objects.requireNonNull(player.getLocation(), "location"));
        PlayerWarpName name = PlayerWarpName.of(text);
        scheduler.async(() -> {
            setPlayerWarp.set(viewer, viewer.name(), name, at);
            scheduler.onEntity(viewer, () -> open(player, viewer));
        });
    }

    public record PlayerWarpScope(boolean managesAll) {}
}
