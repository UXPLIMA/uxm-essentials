package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.warps.domain.WarpCategory;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class WarpCategorySettingsView {

    public static final String SPEC_ID = "warp-category-settings";

    private static final String SPEC_RESOURCE = "modules/warps/gui/warp-category-settings.conf";
    private static final int ROWS = 3;

    private final Menus menus;
    private final Messages messages;
    private final TextInput textInput;
    private final WarpCategoryEdits edits;
    private final BiConsumer<Player, PlayerRef> onBack;

    private @Nullable WarpCategoryParentSelectorMenu parentSelector;

    public WarpCategorySettingsView(
            Menus menus,
            Messages messages,
            TextInput textInput,
            WarpCategoryEdits edits,
            BiConsumer<Player, PlayerRef> onBack) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.edits = Objects.requireNonNull(edits, "edits");
        this.onBack = Objects.requireNonNull(onBack, "onBack");
    }

    public void bind(WarpCategoryParentSelectorMenu parentSelector) {
        this.parentSelector = Objects.requireNonNull(parentSelector, "parentSelector");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.text(bindings, "warp_cat_set_id", ctx -> subject(ctx).id());
        MenuText.markup(bindings, "warp_cat_set_name", ctx -> subject(ctx).displayName());
        MenuText.text(
                bindings,
                "warp_cat_set_material",
                ctx -> subject(ctx).displayMaterial().orElse("BOOK"));
        MenuText.text(
                bindings,
                "warp_cat_set_lore_count",
                ctx -> Integer.toString(subject(ctx).displayLore().size()));
        MenuText.text(
                bindings,
                "warp_cat_set_slot",
                ctx -> Integer.toString(subject(ctx).slot()));
        MenuText.markup(bindings, "warp_cat_set_parent", this::parentName);
        bindings.action("warps:cat-set-name", this::promptName);
        bindings.action("warps:cat-set-material", this::setMaterial);
        bindings.action("warps:cat-set-lore", this::promptLore);
        bindings.action("warps:cat-set-slot", this::promptSlot);
        bindings.action("warps:cat-set-parent", this::openParent);
        bindings.action("warps:cat-set-delete", this::delete);
        bindings.action("warps:cat-set-back", ctx -> onBack.accept(ctx.player(), BukkitRefs.toRef(ctx.viewer())));
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer, WarpCategory category) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(category, "category");
        menus.open(player, SPEC_ID, category);
    }

    private void promptName(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        WarpCategory category = subject(ctx);
        textInput.prompt(
                player,
                InputRequest.of(
                        "warp.category.display-name",
                        WarpsMessageKey.WARP_EDITOR_CATEGORY_SETTINGS_DISPLAY_NAME_PROMPT.key()),
                name -> applyName(player, viewer, category, name),
                () -> open(player, viewer, category));
    }

    void applyName(Player player, PlayerRef viewer, WarpCategory category, String name) {
        edit(player, viewer, category.id(), stored -> stored.withDisplayName(name));
    }

    private void setMaterial(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        WarpCategory category = subject(ctx);
        Material hand = player.getInventory().getItemInMainHand().getType();
        if (hand.isAir()) {
            player.sendMessage(text(viewer, WarpsMessageKey.WARP_EDITOR_ICON_ERROR_HAND));
            open(player, viewer, category);
            return;
        }
        edit(player, viewer, category.id(), stored -> stored.withDisplayMaterial(Optional.of(hand.name())));
    }

    private void promptLore(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        WarpCategory category = subject(ctx);
        textInput.prompt(
                player,
                InputRequest.of(
                        "warp.category.display-lore",
                        WarpsMessageKey.WARP_EDITOR_CATEGORY_SETTINGS_DISPLAY_LORE_PROMPT.key()),
                input -> applyLore(player, viewer, category, input),
                () -> open(player, viewer, category));
    }

    void applyLore(Player player, PlayerRef viewer, WarpCategory category, String input) {
        List<String> lore = splitLines(input);
        edit(player, viewer, category.id(), stored -> stored.withDisplayLore(lore));
    }

    private void promptSlot(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        WarpCategory category = subject(ctx);
        textInput.prompt(
                player,
                InputRequest.of("warp.category.slot", WarpsMessageKey.WARP_EDITOR_CATEGORY_SETTINGS_SLOT_PROMPT.key()),
                input -> applySlot(player, viewer, category, input),
                () -> open(player, viewer, category));
    }

    void applySlot(Player player, PlayerRef viewer, WarpCategory category, String input) {
        int target;
        try {
            target = Integer.parseInt(input.trim());
        } catch (NumberFormatException notANumber) {
            player.sendMessage(text(viewer, WarpsMessageKey.WARP_EDITOR_INVALID_NUMBER));
            open(player, viewer, category);
            return;
        }
        edit(player, viewer, category.id(), stored -> stored.withSlot(target));
    }

    private void openParent(MenuActionContext ctx) {
        if (parentSelector != null) {
            parentSelector.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), subject(ctx));
        }
    }

    private void delete(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        edits.delete(viewer, subject(ctx).id(), after(player, viewer));
    }

    void create(Player player, PlayerRef viewer, WarpCategory category) {
        edits.create(viewer, category, after(player, viewer));
    }

    void edit(Player player, PlayerRef viewer, String id, UnaryOperator<WarpCategory> change) {
        edits.edit(viewer, id, change, after(player, viewer));
    }

    private WarpCategoryEdits.After after(Player player, PlayerRef viewer) {
        return new WarpCategoryEdits.After() {
            @Override
            public void show(WarpCategory category) {
                open(player, viewer, category);
            }

            @Override
            public void gone() {
                onBack.accept(player, viewer);
            }

            @Override
            public void failed() {
                player.sendMessage(text(viewer, WarpsMessageKey.WARP_EDITOR_SAVE_FAILED));
            }
        };
    }

    private String parentName(MenuContext ctx) {
        return subject(ctx)
                .parentCategoryId()
                .orElseGet(() -> messages.resolve(
                        BukkitRefs.toRef(ctx.viewer()), WarpsMessageKey.WARP_EDITOR_VALUE_NONE, Map.of()));
    }

    private WarpCategory subject(MenuContext ctx) {
        return ctx.subject(WarpCategory.class);
    }

    private WarpCategory subject(MenuActionContext ctx) {
        return ctx.subject(WarpCategory.class);
    }

    private Component text(PlayerRef viewer, MessageKey key) {
        return StyledText.render(messages.resolve(viewer, key, Map.of()));
    }

    private static List<String> splitLines(String input) {
        return input.equalsIgnoreCase("none") ? List.of() : Arrays.asList(input.split("\\|"));
    }
}
