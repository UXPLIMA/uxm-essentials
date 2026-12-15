package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.kits.application.port.KitCategoryRepository;
import com.uxplima.uxmessentials.kits.domain.KitCategory;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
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
public final class KitCategorySettingsView {

    public static final String SPEC_ID = "kit-category-settings";

    private static final String SPEC_RESOURCE = "modules/kits/gui/kit-category-settings.conf";
    private static final int ROWS = 3;

    private final Menus menus;
    private final GuiText guiText;
    private final Messages messages;
    private final TextInput textInput;
    private final KitCategoryRepository categoryRepository;
    private final BiConsumer<Player, PlayerRef> onBack;

    private @Nullable KitCategoryParentSelectorMenu parentSelector;

    public KitCategorySettingsView(
            Menus menus,
            GuiText guiText,
            Messages messages,
            TextInput textInput,
            KitCategoryRepository categoryRepository,
            BiConsumer<Player, PlayerRef> onBack) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
        this.onBack = Objects.requireNonNull(onBack, "onBack");
    }

    public void bind(KitCategoryParentSelectorMenu parentSelector) {
        this.parentSelector = Objects.requireNonNull(parentSelector, "parentSelector");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        MenuText.text(bindings, "cat_set_id", ctx -> subject(ctx).id());
        MenuText.markup(bindings, "cat_set_name", ctx -> subject(ctx).displayName());
        MenuText.text(
                bindings,
                "cat_set_material",
                ctx -> subject(ctx).displayMaterial().orElse("BOOK"));
        MenuText.text(
                bindings,
                "cat_set_lore_count",
                ctx -> Integer.toString(subject(ctx).displayLore().size()));
        MenuText.text(
                bindings, "cat_set_slot", ctx -> Integer.toString(subject(ctx).slot()));
        MenuText.markup(bindings, "cat_set_parent", this::parentName);
        bindings.action("kits:cat-set-name", this::promptName);
        bindings.action("kits:cat-set-material", this::setMaterial);
        bindings.action("kits:cat-set-lore", this::promptLore);
        bindings.action("kits:cat-set-slot", this::promptSlot);
        bindings.action("kits:cat-set-parent", this::openParent);
        bindings.action("kits:cat-set-delete", this::delete);
        bindings.action("kits:cat-set-back", ctx -> onBack.accept(ctx.player(), BukkitRefs.toRef(ctx.viewer())));
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer, KitCategory category) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(category, "category");
        menus.open(player, SPEC_ID, category);
    }

    private void promptName(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        KitCategory category = subject(ctx);
        textInput.prompt(
                player,
                InputRequest.of(
                        "kit.category.display-name",
                        KitsMessageKey.KIT_EDITOR_CATEGORY_SETTINGS_DISPLAY_NAME_PROMPT.key()),
                name -> applyName(player, viewer, category, name),
                () -> open(player, viewer, category));
    }

    void applyName(Player player, PlayerRef viewer, KitCategory category, String name) {
        save(player, viewer, category.withDisplayName(name));
    }

    private void setMaterial(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        KitCategory category = subject(ctx);
        org.bukkit.Material hand = player.getInventory().getItemInMainHand().getType();
        if (hand.isAir()) {
            player.sendMessage(guiText.text(viewer, KitsMessageKey.KIT_EDITOR_ERROR_EMPTY_HAND));
            open(player, viewer, category);
            return;
        }
        save(player, viewer, category.withDisplayMaterial(Optional.of(hand.name())));
    }

    private void promptLore(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        KitCategory category = subject(ctx);
        textInput.prompt(
                player,
                InputRequest.of(
                        "kit.category.display-lore",
                        KitsMessageKey.KIT_EDITOR_CATEGORY_SETTINGS_DISPLAY_LORE_PROMPT.key()),
                input -> applyLore(player, viewer, category, input),
                () -> open(player, viewer, category));
    }

    void applyLore(Player player, PlayerRef viewer, KitCategory category, String input) {
        save(player, viewer, category.withDisplayLore(KitViewText.splitLines(input)));
    }

    private void promptSlot(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        KitCategory category = subject(ctx);
        textInput.prompt(
                player,
                InputRequest.of("kit.category.slot", KitsMessageKey.KIT_EDITOR_CATEGORY_SETTINGS_SLOT_PROMPT.key()),
                input -> applySlot(player, viewer, category, input),
                () -> open(player, viewer, category));
    }

    void applySlot(Player player, PlayerRef viewer, KitCategory category, String input) {
        int target;
        try {
            target = Integer.parseInt(input);
        } catch (NumberFormatException notANumber) {
            player.sendMessage(guiText.text(viewer, KitsMessageKey.KIT_EDITOR_ERROR_INVALID_NUMBER));
            open(player, viewer, category);
            return;
        }
        save(player, viewer, category.withSlot(target));
    }

    private void openParent(MenuActionContext ctx) {
        if (parentSelector != null) {
            parentSelector.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), subject(ctx));
        }
    }

    private void delete(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        categoryRepository.delete(subject(ctx).id());
        onBack.accept(player, viewer);
    }

    private void save(Player player, PlayerRef viewer, KitCategory category) {
        categoryRepository.save(category);
        open(player, viewer, category);
    }

    private String parentName(MenuContext ctx) {
        return subject(ctx)
                .parentCategoryId()
                .orElseGet(() -> messages.resolve(
                        BukkitRefs.toRef(ctx.viewer()), KitsMessageKey.KIT_EDITOR_VALUE_NONE, Map.of()));
    }

    private KitCategory subject(MenuContext ctx) {
        return ctx.subject(KitCategory.class);
    }

    private KitCategory subject(MenuActionContext ctx) {
        return ctx.subject(KitCategory.class);
    }
}
