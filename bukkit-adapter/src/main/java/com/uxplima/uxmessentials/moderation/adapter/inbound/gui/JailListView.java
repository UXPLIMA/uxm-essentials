package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.moderation.application.port.JailLocator;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListView;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JailListView {

    public static final String EDIT_SPEC_ID = "moderation-jail-edit";

    private static final String EDIT_SPEC_RESOURCE = "modules/moderation/gui/moderation-jail-edit.conf";
    private static final int EDIT_ROWS = 3;
    private static final Material JAIL_ICON = Material.IRON_BARS;
    private static final String CREATE_KEY = "moderation.jail-create";

    private final Menus menus;
    private final GuiText guiText;
    private final Messages messages;
    private final Scheduler scheduler;
    private final ModerationServices services;
    private final Sanctions sanctions;
    private final JailLocator jailLocator;
    private final TextInput textInput;
    private final AtomicReference<List<String>> snapshot = new AtomicReference<>(List.of());
    private final EntityListView<String> view;

    public JailListView(
            Menus menus,
            GuiText guiText,
            Messages messages,
            Scheduler scheduler,
            ModerationServices services,
            Sanctions sanctions,
            JailLocator jailLocator,
            TextInput textInput,
            EntityListLayout layout) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.services = Objects.requireNonNull(services, "services");
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.jailLocator = Objects.requireNonNull(jailLocator, "jailLocator");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(layout, "layout");
        this.view = EntityListView.<String>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(layout)
                .title(ModerationMessageKey.MOD_GUI_JAIL_LIST_TITLE)
                .navNames(ModerationMessageKey.MOD_GUI_JAIL_LIST_PREV, ModerationMessageKey.MOD_GUI_JAIL_LIST_NEXT)
                .entities(snapshot::get)
                .iconRenderer(this::icon)
                .onSelect((player, name) -> openEdit(player, name))
                .emptyTile(
                        ModerationMessageKey.MOD_GUI_JAIL_LIST_EMPTY_NAME,
                        ModerationMessageKey.MOD_GUI_JAIL_LIST_EMPTY_LORE)
                .onCreate(
                        ModerationMessageKey.MOD_GUI_JAIL_LIST_CREATE,
                        ModerationMessageKey.MOD_GUI_JAIL_LIST_CREATE_LORE,
                        this::promptCreate)
                .build();
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.text(bindings, "mod_jail_edit_jail", ctx -> subject(ctx).name());
        MenuText.markup(bindings, "mod_jail_edit_coords", ctx -> subject(ctx).coords());
        bindings.action("moderation:jail-reanchor", this::reAnchor);
        bindings.action("moderation:jail-goto", this::goTo);
        bindings.action("moderation:jail-delete", this::delete);
        bindings.action("moderation:jail-back", ctx -> open(ctx.player(), BukkitRefs.toRef(ctx.viewer())));
        menus.registerSpec(
                EDIT_SPEC_ID, MenuSpecs.loadOrBundled(EDIT_SPEC_RESOURCE, dataFolder, EDIT_ROWS, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        scheduler.async(() -> {
            snapshot.set(services.listJails().names());
            scheduler.onEntity(viewer, () -> view.open(player, viewer));
        });
    }

    private ItemStack icon(PlayerRef viewer, String name, int position) {
        Map<String, String> placeholders = placeholders(viewer, name);
        return ItemBuilder.of(JAIL_ICON)
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        guiText.text(viewer, ModerationMessageKey.MOD_GUI_JAIL_LIST_ENTRY_NAME, placeholders),
                        guiText.text(viewer, ModerationMessageKey.MOD_GUI_JAIL_LIST_ENTRY_LORE, placeholders),
                        position))
                .build();
    }

    private Map<String, String> placeholders(PlayerRef viewer, String name) {
        return Map.of("jail", name, "coords", TrustedMarkup.of(coords(viewer, name)));
    }

    private String coords(PlayerRef viewer, String name) {
        return jailLocator
                .locate(name)
                .map(at -> StyledText.escape(at.world()) + " " + at.x() + ", " + at.y() + ", " + at.z())
                .orElseGet(
                        () -> messages.resolve(viewer, ModerationMessageKey.MOD_GUI_JAIL_LOCATION_UNKNOWN, Map.of()));
    }

    private void openEdit(Player viewer, String name) {
        scheduler.async(() -> {
            String coords = coords(BukkitRefs.toRef(viewer), name);
            menus.open(viewer, EDIT_SPEC_ID, new JailEdit(name, coords));
        });
    }

    private void reAnchor(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        String name = ctx.subject(JailEdit.class).name();
        scheduler.onEntity(viewer, () -> save(player, viewer, name, position(player)));
    }

    private void goTo(MenuActionContext ctx) {
        ctx.player().closeInventory();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        String name = ctx.subject(JailEdit.class).name();
        services.lane().run(viewer, () -> sanctions.sendToJail(viewer, name));
    }

    private void delete(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        String name = ctx.subject(JailEdit.class).name();
        services.lane().run(viewer, () -> {
            services.delJail().delete(viewer, name);
            open(player, viewer);
        });
    }

    private void promptCreate(Player player) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        InputRequest request = InputRequest.of(CREATE_KEY, ModerationMessageKey.MOD_GUI_JAIL_CREATE_PROMPT.key());
        textInput.prompt(player, request, text -> createOrReopen(player, viewer, text), () -> open(player, viewer));
    }

    private void createOrReopen(Player player, PlayerRef viewer, String text) {
        if (text.isBlank()) {
            open(player, viewer);
        } else {
            createJail(player, viewer, text.strip());
        }
    }

    void createJail(Player player, PlayerRef viewer, String name) {
        scheduler.onEntity(viewer, () -> save(player, viewer, name, position(player)));
    }

    private void save(Player player, PlayerRef viewer, String name, Position at) {
        services.lane().run(viewer, () -> {
            services.setJail().set(viewer, name, at);
            open(player, viewer);
        });
    }

    private JailEdit subject(MenuContext ctx) {
        return ctx.subject(JailEdit.class);
    }

    private static Position position(Player player) {
        return BukkitRefs.toPosition(Objects.requireNonNull(player.getLocation(), "player location"));
    }

    public record JailEdit(String name, String coords) {

        public JailEdit {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(coords, "coords");
        }
    }
}
