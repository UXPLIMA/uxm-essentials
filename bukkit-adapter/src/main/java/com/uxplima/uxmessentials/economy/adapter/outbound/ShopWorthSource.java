package com.uxplima.uxmessentials.economy.adapter.outbound;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Server;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.economy.application.Worth;
import com.uxplima.uxmessentials.economy.application.WorthSource;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ShopWorthSource implements WorthSource {

    private static final String ECONOMY_SHOP_GUI = "EconomyShopGUI";
    private static final String ECONOMY_SHOP_GUI_PREMIUM = "EconomyShopGUI-Premium";
    private static final String HOOK_CLASS = "me.gypopo.economyshopgui.api.EconomyShopGUIHook";

    private final Server server;
    private final Logger log;
    private final String currencyId;
    private final AtomicBoolean warned = new AtomicBoolean();

    private @Nullable Map<String, Worth> catalogue;

    public ShopWorthSource(Server server, Logger log, String currencyId) {
        this.server = Objects.requireNonNull(server, "server");
        this.log = Objects.requireNonNull(log, "log");
        this.currencyId = Objects.requireNonNull(currencyId, "currencyId");
    }

    public static boolean present(Server server) {
        Objects.requireNonNull(server, "server");
        return server.getPluginManager().isPluginEnabled(ECONOMY_SHOP_GUI)
                || server.getPluginManager().isPluginEnabled(ECONOMY_SHOP_GUI_PREMIUM);
    }

    @Override
    public Optional<Worth> unitPrice(String material) {
        Objects.requireNonNull(material, "material");
        return Optional.ofNullable(catalogue().get(material.toLowerCase(Locale.ROOT)));
    }

    private Map<String, Worth> catalogue() {
        Map<String, Worth> cached = catalogue;
        if (cached != null) {
            return cached;
        }
        Map<String, Worth> read = present(server) ? read() : Map.of();
        catalogue = read;
        return read;
    }

    private Map<String, Worth> read() {
        try {
            Class<?> hook = Class.forName(HOOK_CLASS);
            Method sellPrice = itemSellPrice(hook);
            Object sections = hook.getMethod("getShopSections").invoke(null);
            if (!(sections instanceof List<?> ids)) {
                return Map.of();
            }
            Map<String, Worth> prices = new HashMap<>();
            for (Object id : ids) {
                Object section = hook.getMethod("getShopSection", String.class).invoke(null, String.valueOf(id));
                if (section != null) {
                    priceSection(section, sellPrice, prices);
                }
            }
            log.info("event=shop_worth_catalogue_read provider=economyshopgui materials={}", prices.size());
            return Map.copyOf(prices);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            degrade(failure);
            return Map.of();
        }
    }

    private void priceSection(Object section, Method sellPrice, Map<String, Worth> prices)
            throws ReflectiveOperationException {
        Object items = section.getClass().getMethod("getShopItems").invoke(section);
        if (!(items instanceof Iterable<?> shopItems)) {
            return;
        }
        for (Object shopItem : shopItems) {
            ItemStack stack = stackOf(shopItem);
            if (stack == null) {
                continue;
            }
            String material = stack.getType().name().toLowerCase(Locale.ROOT);
            if (prices.containsKey(material)) {
                continue;
            }
            price(sellPrice, shopItem, stack).ifPresent(amount -> prices.put(material, Worth.of(amount, currencyId)));
        }
    }

    private static @Nullable ItemStack stackOf(Object shopItem) throws ReflectiveOperationException {
        Object display = shopItem.getClass().getMethod("getShopItem").invoke(shopItem);
        if (display instanceof ItemStack stack) {
            return stack;
        }
        Object given = shopItem.getClass().getMethod("getItemToGive").invoke(shopItem);
        return given instanceof ItemStack stack ? stack : null;
    }

    private static Optional<BigDecimal> price(Method sellPrice, Object shopItem, ItemStack stack) {
        try {
            Object answer = sellPrice.invoke(null, shopItem, stack.clone(), 1, 0);
            if (!(answer instanceof Number number) || number.doubleValue() < 0) {
                return Optional.empty();
            }
            return Optional.of(BigDecimal.valueOf(number.doubleValue()));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unpriceable) {
            return Optional.empty();
        }
    }

    private static Method itemSellPrice(Class<?> hook) throws NoSuchMethodException {
        for (Method candidate : hook.getMethods()) {
            if (candidate.getName().equals("getItemSellPrice") && candidate.getParameterCount() == 4) {
                return candidate;
            }
        }
        throw new NoSuchMethodException(hook.getName() + "#getItemSellPrice");
    }

    private void degrade(Throwable failure) {
        if (warned.compareAndSet(false, true)) {
            log.warn("event=shop_worth_read_failed provider=economyshopgui reason={}", failure.toString());
        }
    }
}
