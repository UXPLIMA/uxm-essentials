package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.api;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.providers.IconProvider;
import com.uxplima.uxmlib.menu.providers.IconProviderRegistry;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuItemSpec;
import org.jspecify.annotations.NullMarked;

@Deprecated(forRemoval = true, since = "0.6.0")
@SuppressWarnings("removal")
@NullMarked
public final class MenuApiImpl implements MenuApi {

    private final MenuBindings bindings;

    private final ItemRenderer itemRenderer;

    private final IconProviderRegistry iconProviders;

    public MenuApiImpl(MenuBindings bindings, ItemRenderer itemRenderer, IconProviderRegistry iconProviders) {
        this.bindings = Objects.requireNonNull(bindings, "bindings");
        this.itemRenderer = Objects.requireNonNull(itemRenderer, "itemRenderer");
        this.iconProviders = Objects.requireNonNull(iconProviders, "iconProviders");
    }

    @Override
    public void registerAction(String id, Consumer<MenuActionContext> handler) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(handler, "handler");
        bindings.action(id, handler);
    }

    @Override
    public void registerRequirement(String id, BiPredicate<MenuContext, Map<String, String>> handler) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(handler, "handler");
        bindings.condition(id, handler);
    }

    @Override
    public void registerPlaceholder(String id, Function<MenuContext, String> handler) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(handler, "handler");
        MenuText.markup(bindings, id, handler);
    }

    @Override
    public void registerListSource(String id, Function<MenuContext, List<?>> handler) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(handler, "handler");
        bindings.list(id, handler);
    }

    @Override
    public void registerIconProvider(IconProvider provider) {
        Objects.requireNonNull(provider, "provider");
        iconProviders.register(provider);
    }

    @Override
    public ItemStack buildItem(MenuItemSpec spec, MenuContext ctx) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(ctx, "ctx");
        return itemRenderer.render(spec, ctx);
    }
}
