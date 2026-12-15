package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.kits.adapter.outbound.KitItemCodec;
import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KitManagerMenu {

    public static final String SPEC_ID = "kit-manager";

    private static final String SPEC_RESOURCE = "modules/kits/gui/kit-manager.conf";

    private final Menus menus;
    private final Scheduler scheduler;
    private final KitRepository repository;
    private final Messages messages;
    private final KitSettingsView settingsView;
    private final KitCategoryManagerMenu categoryManagerView;
    private final BiConsumer<Player, PlayerRef> createPrompt;

    public KitManagerMenu(
            Menus menus,
            Scheduler scheduler,
            KitRepository repository,
            Messages messages,
            KitSettingsView settingsView,
            KitCategoryManagerMenu categoryManagerView,
            BiConsumer<Player, PlayerRef> createPrompt) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.settingsView = Objects.requireNonNull(settingsView, "settingsView");
        this.categoryManagerView = Objects.requireNonNull(categoryManagerView, "categoryManagerView");
        this.createPrompt = Objects.requireNonNull(createPrompt, "createPrompt");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("kits:manager", ctx -> ctx.subject(KitGrid.class).rows());
        MenuText.text(bindings, "kit_manager_icon", ctx -> material(rowOf(ctx)).name());
        MenuText.markup(bindings, "kit_manager_name", ctx -> name(BukkitRefs.toRef(ctx.viewer()), rowOf(ctx)));
        MenuText.text(
                bindings, "kit_manager_seconds", ctx -> Long.toString(rowOf(ctx).cooldownSeconds()));
        MenuText.markup(bindings, "kit_manager_cost", ctx -> cost(BukkitRefs.toRef(ctx.viewer()), rowOf(ctx)));
        MenuText.markup(
                bindings,
                "kit_manager_permission",
                ctx -> flag(BukkitRefs.toRef(ctx.viewer()), rowOf(ctx).requiresPermission(), true));
        MenuText.markup(
                bindings,
                "kit_manager_onetime",
                ctx -> flag(BukkitRefs.toRef(ctx.viewer()), rowOf(ctx).isOneTime(), false));
        MenuText.markup(
                bindings,
                "kit_manager_firstjoin",
                ctx -> flag(BukkitRefs.toRef(ctx.viewer()), rowOf(ctx).firstJoin(), false));
        MenuText.markup(
                bindings,
                "kit_manager_autoequip",
                ctx -> flag(BukkitRefs.toRef(ctx.viewer()), rowOf(ctx).autoEquip(), false));
        bindings.action("kits:manager-edit", this::edit);
        bindings.action("kits:manager-create", this::create);
        bindings.action("kits:manager-categories", this::categories);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, snapshot()));
    }

    private KitGrid snapshot() {
        return new KitGrid(List.copyOf(repository.all()));
    }

    private KitDefinition rowOf(MenuContext ctx) {
        return ctx.entry(KitDefinition.class);
    }

    private void edit(MenuActionContext ctx) {
        settingsView.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), ctx.entry(KitDefinition.class));
    }

    private void create(MenuActionContext ctx) {
        createPrompt.accept(ctx.player(), BukkitRefs.toRef(ctx.viewer()));
    }

    private void categories(MenuActionContext ctx) {
        categoryManagerView.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()));
    }

    private String name(PlayerRef viewer, KitDefinition kit) {
        if (kit.display().name().isPresent()) {
            return kit.display().name().get();
        }
        return messages.resolve(
                viewer,
                KitsMessageKey.KIT_MENU_ENTRY_NAME,
                Map.of("kit", kit.id().value()));
    }

    private Material material(KitDefinition kit) {
        if (kit.display().material().isPresent()) {
            Material override =
                    Material.matchMaterial(kit.display().material().get().toUpperCase(java.util.Locale.ROOT));
            if (override != null && !override.isAir()) {
                return override;
            }
        }
        if (kit.items().isEmpty()) {
            return Material.CHEST;
        }
        Material type = KitItemCodec.decode(kit.items().get(0)).getType();
        return type.isAir() ? Material.CHEST : type;
    }

    private String cost(PlayerRef viewer, KitDefinition kit) {
        return kit.hasCost()
                ? kit.cost().amount().toPlainString()
                : messages.resolve(viewer, KitsMessageKey.KIT_EDITOR_VALUE_FREE, Map.of());
    }

    private String flag(PlayerRef viewer, boolean value, boolean requiredStyle) {
        MessageKey key;
        if (requiredStyle) {
            key = value ? KitsMessageKey.KIT_EDITOR_VALUE_REQUIRED : KitsMessageKey.KIT_EDITOR_VALUE_NONE;
        } else {
            key = value ? KitsMessageKey.KIT_EDITOR_VALUE_YES : KitsMessageKey.KIT_EDITOR_VALUE_NO;
        }
        return messages.resolve(viewer, key, Map.of());
    }

    public record KitGrid(List<KitDefinition> rows) {

        public KitGrid {
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }
    }
}
