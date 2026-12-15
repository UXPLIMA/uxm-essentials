package com.uxplima.uxmessentials.vaults.adapter.inbound.gui;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.bukkit.Sound;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.inbound.window.WindowOutcome;
import com.uxplima.uxmessentials.shared.adapter.inbound.window.WindowShown;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.PlayerThread;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.vaults.adapter.outbound.VaultItemCodec;
import com.uxplima.uxmessentials.vaults.application.VaultOpenFee;
import com.uxplima.uxmessentials.vaults.application.VaultWindows;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultContents;
import com.uxplima.uxmessentials.vaults.domain.VaultId;
import com.uxplima.uxmessentials.vaults.domain.VaultItemPolicy;
import com.uxplima.uxmessentials.vaults.domain.VaultsMessageKey;
import com.uxplima.uxmlib.gui.Guis;
import com.uxplima.uxmlib.gui.StorageGui;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VaultView {

    private static final String BYPASS_BLACKLIST = DestinationPermissions.VAULT_BYPASS_BLACKLIST;

    private final Messages messages;
    private final MessageSink sink;
    private final VaultWindows<StorageGui> windows;
    private final Scheduler scheduler;
    private final Permissions permissions;
    private final VaultItemPolicy itemPolicy;
    private final @Nullable Sound openSound;
    private final BooleanSupplier running;
    private final Logger log;
    private final Map<StorageGui, Pending> pending = new ConcurrentHashMap<>();

    public VaultView(
            Messages messages,
            MessageSink sink,
            VaultWindows<StorageGui> windows,
            Scheduler scheduler,
            Permissions permissions,
            VaultItemPolicy itemPolicy,
            @Nullable Sound openSound,
            BooleanSupplier running,
            Logger log) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.windows = Objects.requireNonNull(windows, "windows");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.itemPolicy = Objects.requireNonNull(itemPolicy, "itemPolicy");
        this.openSound = openSound;
        this.running = Objects.requireNonNull(running, "running");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void open(
            Player player,
            PlayerRef viewer,
            PlayerRef owner,
            Vault vault,
            VaultOpenFee fee,
            Runnable shown,
            Consumer<NotShown> notShown) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(vault, "vault");
        Objects.requireNonNull(fee, "fee");
        Objects.requireNonNull(shown, "shown");
        Objects.requireNonNull(notShown, "notShown");
        int size = vault.size().slots();
        StorageGui gui = Guis.storage()
                .title(title(viewer, owner, vault.index()))
                .rows(size / 9)
                .build();
        closeOwnOlder(player, viewer, vault.id());
        Optional<VaultContents> seed = windows.claim(viewer, owner, vault, gui);
        if (seed.isEmpty()) {
            giveBack(fee);
            notShown.accept(NotShown.REFUSED);
            notifyAlreadyOpen(viewer, vault.index());
            return;
        }
        ItemStack[] stored = VaultItemCodec.decodeAll(seed.get());
        gui.setContents(stored);
        int rescued = rescueOverflow(player, viewer, stored, size);
        if (rescued > 0) {
            windows.checkpoint(vault.id(), gui, VaultItemCodec.encode(gui.contents()))
                    .ifPresent(this::offTick);
        }
        AtomicBoolean replaced = new AtomicBoolean();
        WindowOutcome outcome = FeeOutcome.of(
                fee,
                () -> {
                    pending.remove(gui);
                    shown.run();
                },
                () -> {
                    pending.remove(gui);
                    releaseUnseen(player, viewer, vault, gui);
                    notShown.accept(replaced.get() ? NotShown.REPLACED : NotShown.REFUSED);
                },
                credit -> refund(fee, credit));
        pending.put(gui, new Pending(viewer, outcome, replaced));
        gui.onClose(event -> {
            outcome.shown();
            if (!windows.holds(vault.id(), gui)) {
                handBackStray(event.getPlayer(), gui);
                return;
            }
            returnBlockedItems(event.getPlayer(), viewer, gui);
            windows.release(vault.id(), gui, VaultItemCodec.encode(gui.contents()))
                    .ifPresent(write -> {
                        gui.getInventory().clear();
                        offTick(write);
                    });
        });
        WindowShown.open(gui, player, scheduler, outcome);
        if (outcome.mayOpen()) {
            playOpenSound(player);
        }
    }

    public void notOpened(VaultOpenFee fee) {
        giveBack(Objects.requireNonNull(fee, "fee"));
    }

    public void viewerLeft(Player player) {
        Objects.requireNonNull(player, "player");
        UUID viewer = player.getUniqueId();
        PlayerRef ref = BukkitRefs.toRef(player);
        pending.forEach((gui, open) -> {
            if (open.viewer().uuid().equals(viewer)) {
                decide(gui, open.outcome());
            }
        });
        windows.releaseLeft(
                        viewer,
                        VaultView::seen,
                        gui -> {
                            returnBlockedItems(player, ref, gui);
                            return VaultItemCodec.encode(gui.contents());
                        },
                        gui -> gui.getInventory().clear())
                .forEach(this::offTick);
    }

    private void releaseUnseen(Player player, PlayerRef viewer, Vault vault, StorageGui gui) {
        if (player.isOnline()) {
            returnBlockedItems(player, viewer, gui);
        }
        windows.release(vault.id(), gui, VaultItemCodec.encode(gui.contents())).ifPresent(this::offTick);
        gui.getInventory().clear();
    }

    private void closeOwnOlder(Player player, PlayerRef viewer, VaultId id) {
        Optional<VaultWindows.Window<StorageGui>> held =
                windows.holder(id).filter(window -> window.viewer().uuid().equals(viewer.uuid()));
        if (held.isEmpty()) {
            return;
        }
        StorageGui old = held.get().window();
        Pending open = pending.get(old);
        if (open != null) {
            open.replaced().set(true);
            decide(old, open.outcome());
        }
        List.copyOf(old.getInventory().getViewers()).forEach(HumanEntity::closeInventory);
        if (windows.holds(id, old)) {
            returnBlockedItems(player, viewer, old);
            writeNow(held.get());
        }
    }

    private void handBackStray(HumanEntity closer, StorageGui gui) {
        org.bukkit.inventory.Inventory contents = gui.getInventory();
        for (ItemStack stack : contents.getContents()) {
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            if (closer instanceof Player player) {
                returnToPlayer(player, stack);
            } else {
                closer.getWorld().dropItemNaturally(closer.getLocation(), stack);
            }
        }
        contents.clear();
    }

    private static void decide(StorageGui gui, WindowOutcome outcome) {
        if (!outcome.settle(seen(gui))) {
            List.copyOf(gui.getInventory().getViewers()).forEach(HumanEntity::closeInventory);
        }
    }

    private static boolean seen(StorageGui gui) {
        return !gui.getInventory().getViewers().isEmpty();
    }

    private void giveBack(VaultOpenFee fee) {
        fee.giveBack().ifPresent(credit -> refund(fee, credit));
    }

    private void refund(VaultOpenFee fee, BooleanSupplier credit) {
        offTick(() -> {
            if (!credit.getAsBoolean()) {
                fee.taken()
                        .ifPresent(paid -> log.warn(
                                "event=vault_open_fee_not_returned amount={} currency={}"
                                        + " (the window did not open and the economy refused the refund: pay it by hand)",
                                paid.amount().toPlainString(),
                                paid.currencyId()));
            }
        });
    }

    private int rescueOverflow(Player opener, PlayerRef viewer, ItemStack[] stored, int size) {
        int returned = 0;
        for (int slot = size; slot < stored.length; slot++) {
            ItemStack stack = stored[slot];
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            returnToPlayer(opener, stack);
            returned += stack.getAmount();
        }
        if (returned > 0) {
            notifyOverflow(viewer, returned);
        }
        return returned;
    }

    private void playOpenSound(Player player) {
        if (openSound == null) {
            return;
        }
        player.playSound(Objects.requireNonNull(player.getLocation(), "player location"), openSound, 1.0f, 1.0f);
    }

    public void stop(Duration timeout) {
        flushAll();
        if (scheduler.onGlobalThread() || !running.getAsBoolean()) {
            awaitWrites(timeout);
        } else {
            scheduler.async(() -> awaitWrites(timeout));
        }
    }

    private void awaitWrites(Duration timeout) {
        if (!windows.awaitIdle(timeout)) {
            log.warn(
                    "event=vault_stop_writes_pending after={} vaults={}"
                            + " (their items may be lost if the server stops now)",
                    timeout,
                    windows.unsettled());
        }
        windows.logUnwritten();
    }

    public void flushAll() {
        decidePending();
        for (VaultWindows.Window<StorageGui> window : windows.held()) {
            if (running.getAsBoolean()) {
                PlayerThread.run(scheduler, window.viewer(), () -> closeOnViewerThread(window), () -> writeNow(window));
            } else {
                writeNow(window);
            }
        }
    }

    private void decidePending() {
        pending.forEach((gui, open) -> {
            WindowOutcome outcome = open.outcome();
            if (running.getAsBoolean()) {
                PlayerThread.run(scheduler, open.viewer(), () -> decide(gui, outcome), outcome::refused);
            } else {
                decide(gui, outcome);
            }
        });
    }

    private void closeOnViewerThread(VaultWindows.Window<StorageGui> window) {
        StorageGui gui = window.window();
        List.copyOf(gui.getInventory().getViewers()).forEach(HumanEntity::closeInventory);
        writeNow(window);
    }

    private void writeNow(VaultWindows.Window<StorageGui> window) {
        StorageGui gui = window.window();
        windows.release(window.vault().id(), gui, VaultItemCodec.encode(gui.contents()))
                .ifPresent(write -> {
                    gui.getInventory().clear();
                    offTick(write);
                });
    }

    public int openCount() {
        return windows.count();
    }

    private void returnBlockedItems(HumanEntity closer, PlayerRef viewer, StorageGui gui) {
        if (itemPolicy.blockedMaterials().isEmpty() || !(closer instanceof Player player)) {
            return;
        }
        if (permissions.has(viewer, BYPASS_BLACKLIST)) {
            return;
        }
        org.bukkit.inventory.Inventory contents = gui.getInventory();
        int returned = 0;
        for (int slot = 0; slot < contents.getSize(); slot++) {
            ItemStack stack = contents.getItem(slot);
            if (stack == null || !itemPolicy.isBlocked(stack.getType().name().toLowerCase(Locale.ROOT))) {
                continue;
            }
            contents.setItem(slot, null);
            returnToPlayer(player, stack);
            returned += stack.getAmount();
        }
        if (returned > 0) {
            notifyBlocked(viewer, returned);
        }
    }

    private void returnToPlayer(Player player, ItemStack stack) {
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(stack);
        overflow.values().forEach(extra -> player.getWorld().dropItemNaturally(player.getLocation(), extra));
    }

    private void notifyBlocked(PlayerRef viewer, int count) {
        sink.deliver(
                viewer,
                messages.resolve(
                        viewer, VaultsMessageKey.VAULT_ITEM_BLOCKED, Map.of("count", Integer.toString(count))));
    }

    private void notifyAlreadyOpen(PlayerRef viewer, int index) {
        sink.deliver(
                viewer,
                messages.resolve(
                        viewer, VaultsMessageKey.VAULT_ALREADY_OPEN, Map.of("index", Integer.toString(index))));
    }

    private void notifyOverflow(PlayerRef viewer, int count) {
        sink.deliver(
                viewer,
                messages.resolve(
                        viewer, VaultsMessageKey.VAULT_OVERFLOW_RETURNED, Map.of("count", Integer.toString(count))));
    }

    private void offTick(Runnable work) {
        if (running.getAsBoolean()) {
            scheduler.async(work);
        } else {
            work.run();
        }
    }

    private Component title(PlayerRef viewer, PlayerRef owner, int index) {
        boolean adminView = !viewer.uuid().equals(owner.uuid());
        MessageKey key = adminView ? VaultsMessageKey.VAULT_ADMIN_TITLE : VaultsMessageKey.VAULT_TITLE;
        Map<String, String> placeholders = adminView
                ? Map.of("player", owner.name(), "index", Integer.toString(index))
                : Map.of("index", Integer.toString(index));
        return StyledText.title(messages.resolve(viewer, key, placeholders));
    }

    private record Pending(PlayerRef viewer, WindowOutcome outcome, AtomicBoolean replaced) {}

    public enum NotShown {
        REFUSED,
        REPLACED
    }
}
