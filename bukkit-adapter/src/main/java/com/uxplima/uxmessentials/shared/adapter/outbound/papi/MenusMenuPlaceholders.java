package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.OpenMenuInfo;

public final class MenusMenuPlaceholders implements MenuPlaceholders {

    private final Menus menus;

    public MenusMenuPlaceholders(Menus menus) {
        this.menus = Objects.requireNonNull(menus, "menus");
    }

    @Override
    public boolean inMenu(UUID player) {
        return menus.currentMenu(player).isPresent();
    }

    @Override
    public Optional<String> openedMenu(UUID player) {
        return menus.currentMenu(player).map(OpenMenuInfo::specId);
    }

    @Override
    public Optional<String> lastMenu(UUID player) {
        return menus.lastMenuId(player);
    }

    @Override
    public OptionalInt page(UUID player) {
        return menus.currentMenu(player)
                .map(info -> OptionalInt.of(info.page()))
                .orElseGet(OptionalInt::empty);
    }

    @Override
    public OptionalInt rows(UUID player) {
        return menus.currentMenu(player)
                .map(info -> OptionalInt.of(info.rows()))
                .orElseGet(OptionalInt::empty);
    }

    @Override
    public Optional<String> argument(UUID player, String name) {
        return menus.currentMenu(player).map(info -> info.arguments().get(name));
    }
}
