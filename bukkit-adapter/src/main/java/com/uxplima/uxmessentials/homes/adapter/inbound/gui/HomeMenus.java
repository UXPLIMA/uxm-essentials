package com.uxplima.uxmessentials.homes.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.homes.application.SetHomeIcon;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeIcon;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HomeMenus {

    public static final String ICON_SPEC_ID = "home-icon";

    private static final String ICON_RESOURCE = "modules/homes/gui/home-icon.conf";

    @FunctionalInterface
    public interface ActionMenuOpener {
        void open(Player player, PlayerRef viewer, Home home);
    }

    private final Menus menus;
    private final Scheduler scheduler;
    private final SetHomeIcon setHomeIcon;
    private final IconSelectorLayout iconLayout;
    private final Material fallbackIcon;
    private final ActionMenuOpener actionMenu;

    public HomeMenus(
            Menus menus,
            Scheduler scheduler,
            SetHomeIcon setHomeIcon,
            IconSelectorLayout iconLayout,
            Material fallbackIcon,
            ActionMenuOpener actionMenu) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.setHomeIcon = Objects.requireNonNull(setHomeIcon, "setHomeIcon");
        this.iconLayout = Objects.requireNonNull(iconLayout, "iconLayout");
        this.fallbackIcon = Objects.requireNonNull(fallbackIcon, "fallbackIcon");
        this.actionMenu = Objects.requireNonNull(actionMenu, "actionMenu");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("homes:icon-palette", ctx -> iconLayout.icons());
        MenuText.text(bindings, "home_icon_name", this::iconName);
        bindings.action("homes:set-icon", this::setIcon);
        bindings.action("homes:reset-icon", this::resetIcon);
        bindings.action("homes:icon-back", this::iconBack);
        menus.registerSpec(ICON_SPEC_ID, MenuSpecs.loadOrBundled(ICON_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    private String iconName(MenuContext ctx) {
        return ctx.entry()
                .filter(Material.class::isInstance)
                .map(Material.class::cast)
                .orElseGet(
                        () -> HomeIconResolver.resolve(ctx.subject(Home.class).icon(), fallbackIcon))
                .name();
    }

    public void openIcons(Player viewer, Home home) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(home, "home");
        menus.open(viewer, ICON_SPEC_ID, home);
    }

    private void setIcon(MenuActionContext ctx) {
        Material material = ctx.entry(Material.class);
        Home home = ctx.subject(Home.class);
        applyIcon(ctx, home, Optional.of(HomeIcon.of(material.name())));
    }

    private void resetIcon(MenuActionContext ctx) {
        Home home = ctx.subject(Home.class);
        applyIcon(ctx, home, Optional.empty());
    }

    private void applyIcon(MenuActionContext ctx, Home home, Optional<HomeIcon> icon) {
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        scheduler.async(() -> {
            setHomeIcon.setIcon(home.owner(), home.slot(), icon);
            scheduler.onEntity(viewer, () -> actionMenu.open(player, viewer, home));
        });
    }

    private void iconBack(MenuActionContext ctx) {
        actionMenu.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), ctx.subject(Home.class));
    }
}
