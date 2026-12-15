package com.uxplima.uxmessentials.survival.adapter.outbound;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.survival.application.SurvivalConfig.SaleNotice;
import com.uxplima.uxmessentials.survival.application.port.SurvivalSales;
import com.uxplima.uxmessentials.survival.domain.SurvivalMessageKey;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class AutoSellNotices {

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final SurvivalSales sales;
    private final SaleNotice mode;
    private final Duration window;
    private final Map<UUID, Pooled> pooled = new ConcurrentHashMap<>();

    public AutoSellNotices(
            Server server,
            Scheduler scheduler,
            Messages messages,
            SurvivalSales sales,
            SaleNotice mode,
            int intervalSeconds) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sales = Objects.requireNonNull(sales, "sales");
        this.mode = Objects.requireNonNull(mode, "mode");
        this.window = Duration.ofSeconds(Math.max(0, intervalSeconds));
    }

    public void sold(Player seller, List<ItemStack> sold, BigDecimal amount) {
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(sold, "sold");
        Objects.requireNonNull(amount, "amount");
        if (mode == SaleNotice.OFF || sold.isEmpty() || amount.signum() <= 0) {
            return;
        }
        if (window.isZero()) {
            send(BukkitRefs.toRef(seller), seller, counted(sold), amount);
            return;
        }
        @Nullable Pooled open = pooled.compute(
                seller.getUniqueId(),
                (key, current) ->
                        current == null ? new Pooled(counted(sold), amount, true) : current.plus(sold, amount));
        if (open != null && open.opening()) {
            PlayerRef ref = BukkitRefs.toRef(seller);
            scheduler.asyncAfter(window, () -> scheduler.onEntity(ref, () -> flush(ref)));
        }
    }

    private void flush(PlayerRef ref) {
        @Nullable Pooled open = pooled.remove(ref.uuid());
        if (open == null) {
            return;
        }
        @Nullable Player live = server.getPlayer(ref.uuid());
        if (live != null) {
            send(ref, live, open.items(), open.total());
        }
    }

    private void send(PlayerRef viewer, Player live, Map<Material, Integer> items, BigDecimal total) {
        String separator = messages.resolve(viewer, SurvivalMessageKey.SURVIVAL_AUTOSELL_SOLD_SEPARATOR, Map.of());
        StringBuilder list = new StringBuilder();
        for (Map.Entry<Material, Integer> entry : items.entrySet()) {
            if (list.length() > 0) {
                list.append(separator);
            }
            list.append(messages.resolve(
                    viewer,
                    SurvivalMessageKey.SURVIVAL_AUTOSELL_SOLD_ENTRY,
                    Map.of("amount", entry.getValue().toString(), "item", itemName(entry.getKey()))));
        }
        SurvivalMessageKey key = mode == SaleNotice.CHAT
                ? SurvivalMessageKey.SURVIVAL_AUTOSELL_SOLD
                : SurvivalMessageKey.SURVIVAL_AUTOSELL_SOLD_BAR;
        String line = messages.resolve(
                viewer, key, Map.of("items", TrustedMarkup.of(list.toString()), "amount", sales.format(total)));
        Component rendered = StyledText.render(line);
        if (mode == SaleNotice.CHAT) {
            live.sendMessage(rendered);
        } else {
            live.sendActionBar(rendered);
        }
    }

    private static String itemName(Material material) {
        return TrustedMarkup.of("<lang:'" + material.translationKey() + "'>");
    }

    private static Map<Material, Integer> counted(List<ItemStack> sold) {
        Map<Material, Integer> counts = new LinkedHashMap<>();
        for (ItemStack item : sold) {
            counts.merge(item.getType(), item.getAmount(), Integer::sum);
        }
        return counts;
    }

    private record Pooled(Map<Material, Integer> items, BigDecimal total, boolean opening) {

        Pooled plus(List<ItemStack> sold, BigDecimal amount) {
            Map<Material, Integer> merged = new LinkedHashMap<>(items);
            for (ItemStack item : sold) {
                merged.merge(item.getType(), item.getAmount(), Integer::sum);
            }
            return new Pooled(merged, total.add(amount), false);
        }
    }
}
