package com.uxplima.uxmessentials.economy.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

import com.uxplima.uxmessentials.economy.application.port.BanknoteStore;
import com.uxplima.uxmessentials.economy.domain.Banknote;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.item.ItemBuilder;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class BanknoteMinter {

    private final NamespacedKey valueKey;
    private final NamespacedKey currencyKey;
    private final NamespacedKey tokenKey;
    private final Messages messages;
    private final BanknoteStore banknoteStore;

    BanknoteMinter(Plugin plugin, Messages messages, BanknoteStore banknoteStore) {
        Objects.requireNonNull(plugin, "plugin");
        this.valueKey = new NamespacedKey(plugin, "banknote_value");
        this.currencyKey = new NamespacedKey(plugin, "banknote_currency");
        this.tokenKey = new NamespacedKey(plugin, "banknote_token");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.banknoteStore = Objects.requireNonNull(banknoteStore, "banknoteStore");
    }

    ItemStack mint(PlayerRef recipient, Money amount) {
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(amount, "amount");
        UUID token = UUID.randomUUID();
        banknoteStore.register(new Banknote(token, amount, System.currentTimeMillis()));
        ItemStack banknote = ItemBuilder.of(Material.PAPER)
                .name(itemText(recipient, EconomyMessageKey.BANKNOTE_ITEM_NAME, Map.of()))
                .lore(List.of(
                        itemText(
                                recipient,
                                EconomyMessageKey.BANKNOTE_ITEM_LORE_VALUE,
                                Map.of(
                                        "value",
                                        amount.amount().toPlainString(),
                                        "currency",
                                        amount.currency().id().value())),
                        itemText(
                                recipient,
                                EconomyMessageKey.BANKNOTE_ITEM_LORE_SIGNATORY,
                                Map.of("signatory", recipient.name())),
                        itemText(recipient, EconomyMessageKey.BANKNOTE_ITEM_LORE_HINT, Map.of())))
                .build();
        tag(banknote, amount, token);
        return banknote;
    }

    private void tag(ItemStack banknote, Money amount, UUID token) {
        ItemMeta meta = banknote.getItemMeta();
        if (meta == null) {
            return;
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(valueKey, PersistentDataType.STRING, amount.amount().toPlainString());
        pdc.set(currencyKey, PersistentDataType.STRING, amount.currency().id().value());
        pdc.set(tokenKey, PersistentDataType.STRING, token.toString());
        banknote.setItemMeta(meta);
    }

    private Component itemText(PlayerRef recipient, EconomyMessageKey key, Map<String, String> placeholders) {
        return StyledText.render(messages.resolve(recipient, key, placeholders))
                .decoration(TextDecoration.ITALIC, false);
    }
}
