package com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerwarps.application.EditPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.IconSpec;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerWarpIconMenu {

    public static final String SPEC_ID = "pwarp-icon";

    public static final String PALETTE_SOURCE = "playerwarps:icon-palette";

    private static final String SPEC_RESOURCE = "modules/playerwarps/gui/pwarp-icon.conf";

    private static final List<Material> PALETTE = List.of(
            Material.GRASS_BLOCK,
            Material.STONE,
            Material.DIRT_PATH,
            Material.OAK_LOG,
            Material.OAK_PLANKS,
            Material.COBBLESTONE,
            Material.BRICKS,
            Material.BOOKSHELF,
            Material.CRAFTING_TABLE,
            Material.FURNACE,
            Material.CHEST,
            Material.ENDER_CHEST,
            Material.BARREL,
            Material.BEACON,
            Material.LODESTONE,
            Material.RESPAWN_ANCHOR,
            Material.ENCHANTING_TABLE,
            Material.ANVIL,
            Material.CAMPFIRE,
            Material.TORCH,
            Material.LANTERN,
            Material.SOUL_LANTERN,
            Material.GLOWSTONE,
            Material.SEA_LANTERN,
            Material.DIAMOND_BLOCK,
            Material.GOLD_BLOCK,
            Material.IRON_BLOCK,
            Material.EMERALD_BLOCK,
            Material.NETHERITE_BLOCK,
            Material.LAPIS_BLOCK,
            Material.REDSTONE_BLOCK,
            Material.COMPASS,
            Material.CLOCK,
            Material.MAP,
            Material.ENDER_PEARL,
            Material.NETHER_STAR,
            Material.ELYTRA,
            Material.DIAMOND_SWORD,
            Material.BOW,
            Material.SHIELD,
            Material.OAK_SAPLING,
            Material.CAKE);

    private final Menus menus;
    private final Scheduler scheduler;
    private final EditPlayerWarp editPlayerWarp;
    private final BiConsumer<Player, PlayerWarpName> manageOpener;

    public PlayerWarpIconMenu(
            Menus menus,
            Scheduler scheduler,
            EditPlayerWarp editPlayerWarp,
            BiConsumer<Player, PlayerWarpName> manageOpener) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.editPlayerWarp = Objects.requireNonNull(editPlayerWarp, "editPlayerWarp");
        this.manageOpener = Objects.requireNonNull(manageOpener, "manageOpener");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list(PALETTE_SOURCE, ctx -> PALETTE);
        MenuText.text(
                bindings,
                "pwarp_icon_material",
                ctx -> ctx.entry(Material.class).name());
        bindings.action("playerwarps:icon-set", this::setIcon);
        bindings.action("playerwarps:icon-reset", this::resetIcon);
        bindings.action("playerwarps:icon-back", this::back);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player viewer, PlayerWarpName name) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(name, "name");
        scheduler.onEntity(BukkitRefs.toRef(viewer), () -> menus.open(viewer, SPEC_ID, name));
    }

    private void setIcon(MenuActionContext ctx) {
        Material material = ctx.entry(Material.class);
        apply(ctx, Optional.of(IconSpec.of(material.name())));
    }

    private void resetIcon(MenuActionContext ctx) {
        apply(ctx, Optional.empty());
    }

    private void apply(MenuActionContext ctx, Optional<IconSpec> icon) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = ctx.subject(PlayerWarpName.class);
        scheduler.async(() -> {
            editPlayerWarp.setIcon(viewer, name, icon);
            manageOpener.accept(ctx.viewer(), name);
        });
    }

    private void back(MenuActionContext ctx) {
        manageOpener.accept(ctx.viewer(), ctx.subject(PlayerWarpName.class));
    }
}
