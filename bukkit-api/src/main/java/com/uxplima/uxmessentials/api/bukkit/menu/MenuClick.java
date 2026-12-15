package com.uxplima.uxmessentials.api.bukkit.menu;

import java.util.Map;

import org.bukkit.entity.Player;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface MenuClick {

    MenuView view();

    Player player();

    MenuClickKind kind();

    Map<String, String> args();

    String arg();
}
