package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.api;

import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmlib.menu.providers.IconProvider;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuItemSpec;
import org.jspecify.annotations.NullMarked;

@Deprecated(forRemoval = true, since = "0.6.0")
@NullMarked
public interface MenuApi {

    void registerAction(String id, Consumer<MenuActionContext> handler);

    void registerRequirement(String id, BiPredicate<MenuContext, Map<String, String>> handler);

    void registerPlaceholder(String id, Function<MenuContext, String> handler);

    void registerListSource(String id, Function<MenuContext, List<?>> handler);

    void registerIconProvider(IconProvider provider);

    ItemStack buildItem(MenuItemSpec spec, MenuContext ctx);
}
