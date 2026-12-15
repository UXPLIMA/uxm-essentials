package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.kits.adapter.outbound.KitItemCodec;
import com.uxplima.uxmessentials.kits.application.DelKit;
import com.uxplima.uxmessentials.kits.application.KitEditor;
import com.uxplima.uxmessentials.kits.domain.KitCost;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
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
public final class KitSettingsView {

    public static final String SPEC_ID = "kit-settings";

    private static final String SPEC_RESOURCE = "modules/kits/gui/kit-settings.conf";
    private static final int ROWS = 3;

    private final Menus menus;
    private final GuiText guiText;
    private final Messages messages;
    private final TextInput textInput;
    private final KitEditor kitEditor;
    private final DelKit delKit;
    private final KitEditorView editorView;
    private final BiConsumer<Player, PlayerRef> onBack;

    private @Nullable KitCategorySelectorMenu categorySelector;

    public KitSettingsView(
            Menus menus,
            GuiText guiText,
            Messages messages,
            TextInput textInput,
            KitEditor kitEditor,
            DelKit delKit,
            KitEditorView editorView,
            BiConsumer<Player, PlayerRef> onBack) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.kitEditor = Objects.requireNonNull(kitEditor, "kitEditor");
        this.delKit = Objects.requireNonNull(delKit, "delKit");
        this.editorView = Objects.requireNonNull(editorView, "editorView");
        this.onBack = Objects.requireNonNull(onBack, "onBack");
    }

    public void bind(KitCategorySelectorMenu categorySelector) {
        this.categorySelector = Objects.requireNonNull(categorySelector, "categorySelector");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        registerPlaceholders(bindings);
        registerActions(bindings);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
    }

    private void registerPlaceholders(MenuBindings bindings) {
        MenuText.text(bindings, "kit_set_id", ctx -> subject(ctx).id().value());
        MenuText.text(bindings, "kit_set_perm_material", ctx -> subject(ctx).permission() ? "PAPER" : "BARRIER");
        MenuText.markup(
                bindings,
                "kit_set_permission",
                ctx -> required(ctx, subject(ctx).permission()));
        MenuText.markup(
                bindings, "kit_set_onetime", ctx -> yesNo(ctx, subject(ctx).oneTime()));
        MenuText.text(
                bindings, "kit_set_cooldown", ctx -> Long.toString(subject(ctx).cooldownSeconds()));
        MenuText.markup(bindings, "kit_set_cost", this::cost);
        MenuText.markup(bindings, "kit_set_display_name", this::displayName);
        MenuText.text(
                bindings,
                "kit_set_display_material",
                ctx -> displayMaterial(subject(ctx)).name().toLowerCase(Locale.ROOT));
        MenuText.text(
                bindings,
                "kit_set_display_material_icon",
                ctx -> displayMaterial(subject(ctx)).name());
        MenuText.text(
                bindings,
                "kit_set_display_lore_count",
                ctx -> Integer.toString(subject(ctx).display().lore().size()));
        MenuText.text(
                bindings,
                "kit_set_commands_count",
                ctx -> Integer.toString(subject(ctx).commands().size()));
        MenuText.markup(
                bindings, "kit_set_firstjoin", ctx -> yesNo(ctx, subject(ctx).firstJoin()));
        MenuText.markup(
                bindings, "kit_set_autoequip", ctx -> yesNo(ctx, subject(ctx).autoEquip()));
        MenuText.markup(bindings, "kit_set_category", this::category);
    }

    private void registerActions(MenuBindings bindings) {
        bindings.action("kits:settings-edit-items", this::editItems);
        bindings.action(
                "kits:settings-permission",
                ctx -> save(ctx, subject(ctx).withPermission(!subject(ctx).permission())));
        bindings.action(
                "kits:settings-onetime",
                ctx -> save(ctx, subject(ctx).withOneTime(!subject(ctx).oneTime())));
        bindings.action("kits:settings-cooldown", this::promptCooldown);
        bindings.action("kits:settings-cost", this::promptCost);
        bindings.action("kits:settings-display-name", this::promptDisplayName);
        bindings.action("kits:settings-display-material", this::setDisplayMaterial);
        bindings.action("kits:settings-display-lore", this::promptDisplayLore);
        bindings.action("kits:settings-commands", this::promptCommands);
        bindings.action(
                "kits:settings-firstjoin",
                ctx -> save(ctx, subject(ctx).withFirstJoin(!subject(ctx).firstJoin())));
        bindings.action(
                "kits:settings-autoequip",
                ctx -> save(ctx, subject(ctx).withAutoEquip(!subject(ctx).autoEquip())));
        bindings.action("kits:settings-delete", this::delete);
        bindings.action("kits:settings-category", this::openCategory);
        bindings.action("kits:settings-back", ctx -> onBack.accept(ctx.player(), BukkitRefs.toRef(ctx.viewer())));
    }

    public void open(Player player, PlayerRef viewer, KitDefinition kit) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(kit, "kit");
        menus.open(player, SPEC_ID, kit);
    }

    private void editItems(MenuActionContext ctx) {
        Player player = ctx.player();
        player.closeInventory();
        editorView.open(player, BukkitRefs.toRef(ctx.viewer()), subject(ctx));
    }

    private void promptCooldown(MenuActionContext ctx) {
        KitDefinition kit = subject(ctx);
        prompt(
                ctx,
                "kit.cooldown",
                KitsMessageKey.KIT_EDITOR_PROMPT_COOLDOWN,
                kit,
                input -> applyCooldown(ctx.player(), BukkitRefs.toRef(ctx.viewer()), kit, input));
    }

    void applyCooldown(Player player, PlayerRef viewer, KitDefinition kit, String input) {
        long seconds;
        try {
            seconds = Long.parseLong(input);
        } catch (NumberFormatException notANumber) {
            player.sendMessage(guiText.text(viewer, KitsMessageKey.KIT_EDITOR_ERROR_INVALID_NUMBER));
            open(player, viewer, kit);
            return;
        }
        if (seconds < 0) {
            player.sendMessage(guiText.text(viewer, KitsMessageKey.KIT_EDITOR_ERROR_NEGATIVE_COOLDOWN));
            open(player, viewer, kit);
            return;
        }
        save(player, viewer, kit.withCooldown(Duration.ofSeconds(seconds)));
    }

    private void promptCost(MenuActionContext ctx) {
        KitDefinition kit = subject(ctx);
        prompt(
                ctx,
                "kit.cost",
                KitsMessageKey.KIT_EDITOR_PROMPT_COST,
                kit,
                input -> applyCost(ctx.player(), BukkitRefs.toRef(ctx.viewer()), kit, input));
    }

    void applyCost(Player player, PlayerRef viewer, KitDefinition kit, String input) {
        if (input.equalsIgnoreCase("free") || input.equalsIgnoreCase("0")) {
            save(player, viewer, kit.withCost(KitCost.free()));
            return;
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(input);
        } catch (NumberFormatException notANumber) {
            player.sendMessage(guiText.text(viewer, KitsMessageKey.KIT_EDITOR_ERROR_INVALID_NUMBER));
            open(player, viewer, kit);
            return;
        }
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            player.sendMessage(guiText.text(viewer, KitsMessageKey.KIT_EDITOR_ERROR_NEGATIVE_COST));
            open(player, viewer, kit);
            return;
        }
        save(player, viewer, kit.withCost(KitCost.of(amount)));
    }

    private void promptDisplayName(MenuActionContext ctx) {
        KitDefinition kit = subject(ctx);
        prompt(
                ctx,
                "kit.display-name",
                KitsMessageKey.KIT_EDITOR_PROMPT_DISPLAY_NAME,
                kit,
                input -> applyDisplayName(ctx.player(), BukkitRefs.toRef(ctx.viewer()), kit, input));
    }

    void applyDisplayName(Player player, PlayerRef viewer, KitDefinition kit, String input) {
        Optional<String> name = input.equalsIgnoreCase("none") ? Optional.empty() : Optional.of(input);
        save(player, viewer, kit.withDisplayName(name));
    }

    private void setDisplayMaterial(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        KitDefinition kit = subject(ctx);
        Material hand = player.getInventory().getItemInMainHand().getType();
        if (hand.isAir()) {
            player.sendMessage(guiText.text(viewer, KitsMessageKey.KIT_EDITOR_ERROR_EMPTY_HAND));
            open(player, viewer, kit);
            return;
        }
        save(player, viewer, kit.withDisplayMaterial(Optional.of(hand.name())));
    }

    private void promptDisplayLore(MenuActionContext ctx) {
        KitDefinition kit = subject(ctx);
        prompt(
                ctx,
                "kit.display-lore",
                KitsMessageKey.KIT_EDITOR_PROMPT_DISPLAY_LORE,
                kit,
                input -> applyDisplayLore(ctx.player(), BukkitRefs.toRef(ctx.viewer()), kit, input));
    }

    void applyDisplayLore(Player player, PlayerRef viewer, KitDefinition kit, String input) {
        save(player, viewer, kit.withDisplayLore(KitViewText.splitLines(input)));
    }

    private void promptCommands(MenuActionContext ctx) {
        KitDefinition kit = subject(ctx);
        prompt(
                ctx,
                "kit.commands",
                KitsMessageKey.KIT_EDITOR_PROMPT_COMMANDS,
                kit,
                input -> applyCommands(ctx.player(), BukkitRefs.toRef(ctx.viewer()), kit, input));
    }

    void applyCommands(Player player, PlayerRef viewer, KitDefinition kit, String input) {
        save(player, viewer, kit.withCommands(KitViewText.splitLines(input)));
    }

    private void delete(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        player.closeInventory();
        delKit.delete(viewer, subject(ctx).id());
        onBack.accept(player, viewer);
    }

    private void openCategory(MenuActionContext ctx) {
        if (categorySelector != null) {
            categorySelector.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), subject(ctx));
        }
    }

    private void prompt(
            MenuActionContext ctx,
            String inputKey,
            MessageKey promptKey,
            KitDefinition kit,
            java.util.function.Consumer<String> action) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        player.closeInventory();
        textInput.prompt(player, InputRequest.of(inputKey, promptKey.key()), action, () -> open(player, viewer, kit));
    }

    private void save(MenuActionContext ctx, KitDefinition kit) {
        save(ctx.player(), BukkitRefs.toRef(ctx.viewer()), kit);
    }

    private void save(Player player, PlayerRef viewer, KitDefinition kit) {
        kitEditor.save(viewer, kit);
        open(player, viewer, kit);
    }

    private String cost(MenuContext ctx) {
        KitDefinition kit = subject(ctx);
        return kit.hasCost()
                ? kit.cost().amount().toPlainString()
                : messages.resolve(BukkitRefs.toRef(ctx.viewer()), KitsMessageKey.KIT_EDITOR_VALUE_FREE, Map.of());
    }

    private String displayName(MenuContext ctx) {
        return subject(ctx)
                .display()
                .name()
                .orElseGet(() -> messages.resolve(
                        BukkitRefs.toRef(ctx.viewer()), KitsMessageKey.KIT_EDITOR_VALUE_NONE, Map.of()));
    }

    private String category(MenuContext ctx) {
        return subject(ctx)
                .categoryId()
                .orElseGet(() -> messages.resolve(
                        BukkitRefs.toRef(ctx.viewer()), KitsMessageKey.KIT_EDITOR_VALUE_NONE, Map.of()));
    }

    private Material displayMaterial(KitDefinition kit) {
        if (kit.display().material().isPresent()) {
            Material parsed =
                    Material.matchMaterial(kit.display().material().get().toUpperCase(Locale.ROOT));
            if (parsed != null && !parsed.isAir()) {
                return parsed;
            }
        }
        if (kit.items().isEmpty()) {
            return Material.CHEST;
        }
        Material type = KitItemCodec.decode(kit.items().get(0)).getType();
        return type.isAir() ? Material.CHEST : type;
    }

    private String required(MenuContext ctx, boolean value) {
        return messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                value ? KitsMessageKey.KIT_EDITOR_VALUE_REQUIRED : KitsMessageKey.KIT_EDITOR_VALUE_NONE,
                Map.of());
    }

    private String yesNo(MenuContext ctx, boolean value) {
        return messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                value ? KitsMessageKey.KIT_EDITOR_VALUE_YES : KitsMessageKey.KIT_EDITOR_VALUE_NO,
                Map.of());
    }

    private KitDefinition subject(MenuContext ctx) {
        return ctx.subject(KitDefinition.class);
    }

    private KitDefinition subject(MenuActionContext ctx) {
        return ctx.subject(KitDefinition.class);
    }
}
