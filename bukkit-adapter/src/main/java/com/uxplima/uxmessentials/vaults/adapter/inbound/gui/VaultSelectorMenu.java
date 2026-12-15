package com.uxplima.uxmessentials.vaults.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.vaults.application.ListVaults;
import com.uxplima.uxmessentials.vaults.application.OpenVault;
import com.uxplima.uxmessentials.vaults.application.OpenedVault;
import com.uxplima.uxmessentials.vaults.application.VaultAmountQuota;
import com.uxplima.uxmessentials.vaults.application.VaultChargeSettings;
import com.uxplima.uxmessentials.vaults.application.VaultNotifier;
import com.uxplima.uxmessentials.vaults.application.VaultSummary;
import com.uxplima.uxmessentials.vaults.domain.VaultAmount;
import com.uxplima.uxmessentials.vaults.domain.VaultError;
import com.uxplima.uxmessentials.vaults.domain.VaultsMessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VaultSelectorMenu {

    public static final String SPEC_ID = "vault-selector";

    private static final String SPEC_RESOURCE = "modules/vaults/gui/vault-selector.conf";

    private static final int MAX_DISPLAY_NAME = 48;

    private final Menus menus;
    private final Messages messages;
    private final MessageSink sink;
    private final Scheduler scheduler;
    private final ListVaults listVaults;
    private final VaultAmountQuota amountQuota;
    private final OpenVault openVault;
    private final VaultView view;
    private final VaultNotifier notifier;
    private final VaultChargeSettings chargeSettings;
    private final VaultSelectorSettings settings;

    public VaultSelectorMenu(
            Menus menus,
            Messages messages,
            MessageSink sink,
            Scheduler scheduler,
            ListVaults listVaults,
            VaultAmountQuota amountQuota,
            OpenVault openVault,
            VaultView view,
            VaultNotifier notifier,
            VaultChargeSettings chargeSettings,
            VaultSelectorSettings settings) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.listVaults = Objects.requireNonNull(listVaults, "listVaults");
        this.amountQuota = Objects.requireNonNull(amountQuota, "amountQuota");
        this.openVault = Objects.requireNonNull(openVault, "openVault");
        this.view = Objects.requireNonNull(view, "view");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.chargeSettings = Objects.requireNonNull(chargeSettings, "chargeSettings");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("vault:slots", this::slots);
        MenuText.text(bindings, "vault_icon", this::icon);
        MenuText.markup(bindings, "vault_name", this::name);
        MenuText.markup(bindings, "vault_lore", this::lore);
        bindings.action("vault:open-slot", this::openSlot);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 3, EngineLog.of(log)));
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        menus.open(viewer, SPEC_ID, null);
    }

    private List<VaultSlot> slots(MenuContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        List<VaultSummary> owned = listVaults.list(viewer).asValue().orElse(List.of());
        Map<Integer, VaultSummary> byIndex =
                owned.stream().collect(Collectors.toMap(VaultSummary::index, summary -> summary));
        int cap = displayCap(viewer, byIndex.keySet());
        List<VaultSlot> out = new ArrayList<>();
        for (int index = 1; index <= cap; index++) {
            VaultSummary summary = byIndex.get(index);
            if (summary != null) {
                out.add(new VaultSlot(index, summary));
            } else if (settings.showLocked()) {
                out.add(new VaultSlot(index, null));
            }
        }
        return out;
    }

    private int displayCap(PlayerRef viewer, java.util.Set<Integer> owned) {
        int highestOwned = owned.stream().mapToInt(Integer::intValue).max().orElse(0);
        VaultAmount amount = amountQuota.resolve(viewer);
        if (amount.unlimited()) {
            return highestOwned;
        }
        return Math.max(highestOwned, amount.cap());
    }

    private String icon(MenuContext ctx) {
        VaultSlot slot = ctx.entry(VaultSlot.class);
        VaultSummary summary = slot.summary();
        if (summary == null) {
            return settings.lockedIcon().name();
        }
        return settings.iconFor(summary.iconMaterial()).name();
    }

    private String name(MenuContext ctx) {
        VaultSlot slot = ctx.entry(VaultSlot.class);
        VaultSummary summary = slot.summary();
        if (summary == null) {
            return resolve(
                    BukkitRefs.toRef(ctx.viewer()),
                    VaultsMessageKey.VAULT_SELECTOR_LOCKED_NAME,
                    "index",
                    Integer.toString(slot.index()));
        }
        String custom = summary.displayName();
        if (custom == null || custom.isBlank()) {
            return resolve(
                    BukkitRefs.toRef(ctx.viewer()),
                    VaultsMessageKey.VAULT_SELECTOR_ENTRY_NAME,
                    "index",
                    Integer.toString(summary.index()));
        }
        return resolve(
                BukkitRefs.toRef(ctx.viewer()), VaultsMessageKey.VAULT_SELECTOR_NAMED_ENTRY, "name", clamped(custom));
    }

    private String lore(MenuContext ctx) {
        VaultSlot slot = ctx.entry(VaultSlot.class);
        if (slot.summary() == null) {
            return resolve(
                    BukkitRefs.toRef(ctx.viewer()),
                    VaultsMessageKey.VAULT_SELECTOR_LOCKED_LORE,
                    "index",
                    Integer.toString(slot.index()));
        }
        return messages.resolve(BukkitRefs.toRef(ctx.viewer()), VaultsMessageKey.VAULT_SELECTOR_ENTRY_LORE, Map.of());
    }

    private static String clamped(String name) {
        return name.length() > MAX_DISPLAY_NAME ? name.substring(0, MAX_DISPLAY_NAME) : name;
    }

    private String resolve(PlayerRef viewer, MessageKey key, String token, String value) {
        return messages.resolve(viewer, key, Map.of(token, value));
    }

    private void openSlot(MenuActionContext ctx) {
        VaultSlot slot = ctx.entry(VaultSlot.class);
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        if (slot.summary() == null) {
            sink.deliver(
                    viewer,
                    messages.resolve(
                            viewer,
                            VaultsMessageKey.VAULT_SELECTOR_LOCKED_CLICK,
                            Map.of("index", Integer.toString(slot.index()))));
            return;
        }
        org.bukkit.entity.Player player = ctx.player();
        int index = slot.index();
        scheduler.async(() -> {
            Result<OpenedVault, VaultError> resolved = openVault.open(viewer, index);
            if (resolved.isErr()) {
                scheduler.onEntity(viewer, () -> reject(viewer, index, resolved.errorOrThrow()));
                return;
            }
            OpenedVault opened = resolved.orElseThrow();
            scheduler.onEntity(
                    viewer,
                    () -> {
                        player.closeInventory();
                        view.open(
                                player,
                                viewer,
                                viewer,
                                opened.vault(),
                                opened.fee(),
                                () -> notifier.opened(viewer, index),
                                why -> {});
                    },
                    () -> view.notOpened(opened.fee()));
        });
    }

    private void reject(PlayerRef viewer, int index, VaultError error) {
        switch (error) {
            case AMOUNT_EXCEEDED -> notifier.amountExceeded(viewer, index);
            case NONE_OWNED -> notifier.noneOwned(viewer);
            case CANNOT_AFFORD ->
                notifier.cannotAfford(viewer, chargeSettings.costToOpen().toPlainString());
            case DELETE_UNKNOWN -> notifier.deleteUnknown(viewer, index);
            case VAULT_UNKNOWN -> notifier.renameUnknown(viewer, index);
        }
    }

    public record VaultSlot(int index, @Nullable VaultSummary summary) {

        public VaultSlot {
            if (index < 1) {
                throw new IllegalArgumentException("vault index must be at least 1: " + index);
            }
        }
    }

    public record VaultSelectorSettings(GuiLayout layout, Material ownedIcon, Material lockedIcon, boolean showLocked) {

        public VaultSelectorSettings {
            Objects.requireNonNull(layout, "layout");
            Objects.requireNonNull(ownedIcon, "ownedIcon");
            Objects.requireNonNull(lockedIcon, "lockedIcon");
        }

        public Material iconFor(@Nullable String materialName) {
            if (materialName == null || materialName.isBlank()) {
                return ownedIcon;
            }
            Material parsed = Material.matchMaterial(materialName);
            return parsed != null && !parsed.isAir() ? parsed : ownedIcon;
        }
    }
}
