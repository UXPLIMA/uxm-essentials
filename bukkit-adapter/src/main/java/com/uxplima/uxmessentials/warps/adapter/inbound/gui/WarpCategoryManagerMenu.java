package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.application.port.WarpCategoryRepository;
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
public final class WarpCategoryManagerMenu {

    public static final String SPEC_ID = "warp-category-manager";

    private static final String SPEC_RESOURCE = "modules/warps/gui/warp-category-manager.conf";

    private final Menus menus;
    private final Messages messages;
    private final Scheduler scheduler;
    private final WarpCategoryRepository categoryRepository;
    private final TextInput textInput;

    private @Nullable WarpCategorySettingsView settingsView;

    private @Nullable BiConsumer<Player, PlayerRef> onBack;

    public WarpCategoryManagerMenu(
            Menus menus,
            Messages messages,
            Scheduler scheduler,
            WarpCategoryRepository categoryRepository,
            TextInput textInput) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
    }

    public void bind(WarpCategorySettingsView settingsView, BiConsumer<Player, PlayerRef> onBack) {
        this.settingsView = Objects.requireNonNull(settingsView, "settingsView");
        this.onBack = Objects.requireNonNull(onBack, "onBack");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list(
                "warps:category-manager", ctx -> ctx.subject(Listing.class).categories());
        MenuText.text(
                bindings,
                "warp_manager_category_icon",
                ctx -> WarpCategoryIcons.material(categoryOf(ctx)).name());
        MenuText.markup(
                bindings, "warp_manager_category_name", ctx -> categoryOf(ctx).displayName());
        MenuText.markup(bindings, "warp_manager_category_lore", this::lore);
        bindings.action("warps:category-manager-open", this::openClicked);
        bindings.action("warps:category-manager-create", this::createClicked);
        bindings.action("warps:category-manager-back", this::backClicked);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        scheduler.onEntity(
                viewer, () -> menus.open(player, SPEC_ID, new Listing(List.copyOf(categoryRepository.all()))));
    }

    private String lore(MenuContext ctx) {
        WarpCategory category = categoryOf(ctx);
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        List<String> lines = new ArrayList<>(category.displayLore());
        lines.add("");
        lines.add(text(viewer, WarpsMessageKey.WARP_EDITOR_CATEGORY_ICON_ID, Map.of("id", category.id())));
        lines.add(text(
                viewer,
                WarpsMessageKey.WARP_EDITOR_CATEGORY_ICON_SLOT,
                Map.of("slot", Integer.toString(category.slot()))));
        lines.add(text(
                viewer,
                WarpsMessageKey.WARP_EDITOR_CATEGORY_ICON_PARENT,
                Map.of("parent", category.parentCategoryId().orElse(none(viewer)))));
        lines.add("");
        lines.add(text(viewer, WarpsMessageKey.WARP_EDITOR_CATEGORY_LORE_EDIT_HINT, Map.of()));
        return String.join("\n", lines);
    }

    private void openClicked(MenuActionContext ctx) {
        openSettings(ctx.player(), BukkitRefs.toRef(ctx.viewer()), ctx.entry(WarpCategory.class));
    }

    private void createClicked(MenuActionContext ctx) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        textInput.prompt(
                player,
                InputRequest.of("warp.category.create-name", WarpsMessageKey.WARP_EDITOR_CATEGORY_PROMPT_CREATE.key()),
                name -> create(player, viewer, name),
                () -> open(player, viewer));
    }

    private void backClicked(MenuActionContext ctx) {
        if (onBack != null) {
            onBack.accept(ctx.player(), BukkitRefs.toRef(ctx.viewer()));
        }
    }

    void create(Player player, PlayerRef viewer, String name) {
        String clean = sanitizeId(name);
        if (clean.isEmpty()) {
            player.sendMessage(StyledText.render(
                    messages.resolve(viewer, WarpsMessageKey.WARP_MANAGER_ERROR_INVALID_NAME, Map.of())));
            return;
        }
        WarpCategory category = new WarpCategory(clean, name, Optional.empty(), List.of(), 0, Optional.empty());
        if (settingsView != null) {
            settingsView.create(player, viewer, category);
        }
    }

    private void openSettings(Player player, PlayerRef viewer, WarpCategory category) {
        if (settingsView != null) {
            settingsView.open(player, viewer, category);
        }
    }

    private String none(PlayerRef viewer) {
        return messages.fragment(viewer, WarpsMessageKey.WARP_EDITOR_VALUE_NONE, Map.of());
    }

    private String text(PlayerRef viewer, WarpsMessageKey key, Map<String, String> placeholders) {
        return messages.resolve(viewer, key, placeholders);
    }

    private static WarpCategory categoryOf(MenuContext ctx) {
        return ctx.entry(WarpCategory.class);
    }

    private static String sanitizeId(String name) {
        String clean = name.trim().toLowerCase(Locale.ROOT);
        return clean.contains(" ") ? "" : clean;
    }

    public record Listing(List<WarpCategory> categories) {

        public Listing {
            categories = List.copyOf(Objects.requireNonNull(categories, "categories"));
        }
    }
}
