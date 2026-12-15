package com.uxplima.uxmessentials.staff.adapter.outbound;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.adapter.StaffGadgetItems;
import com.uxplima.uxmessentials.staff.adapter.StaffSettings;
import com.uxplima.uxmessentials.staff.application.port.StaffLoadoutCapture;
import com.uxplima.uxmessentials.staff.application.port.StaffVanish;
import com.uxplima.uxmessentials.staff.domain.LoadoutBlob;
import com.uxplima.uxmessentials.staff.domain.SavedLoadout;
import com.uxplima.uxmessentials.vaults.adapter.outbound.VaultItemCodec;
import com.uxplima.uxmessentials.vaults.domain.VaultContents;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitStaffLoadoutCapture implements StaffLoadoutCapture {

    private static final int MAIN_INVENTORY_SLOTS = 36;
    private static final int INFINITE_TICKS = -1;

    private final StaffSettings settings;
    private final StaffGadgetItems gadgetItems;
    private final StaffVanish vanish;

    public BukkitStaffLoadoutCapture(StaffSettings settings, StaffGadgetItems gadgetItems, StaffVanish vanish) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.gadgetItems = Objects.requireNonNull(gadgetItems, "gadgetItems");
        this.vanish = Objects.requireNonNull(vanish, "vanish");
    }

    @Override
    public SavedLoadout capture(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return emptyLoadout();
        }
        player.closeInventory();
        PlayerInventory inventory = player.getInventory();
        return new SavedLoadout(
                blob(inventory.getStorageContents()),
                blob(inventory.getArmorContents()),
                blob(new ItemStack[] {inventory.getItemInOffHand()}),
                inventory.getHeldItemSlot(),
                player.getLevel(),
                player.getExp(),
                player.getGameMode().name(),
                player.isFlying(),
                player.getAllowFlight(),
                StaffEffectCodec.encode(player.getActivePotionEffects()),
                vanish.isVanished(who));
    }

    @Override
    public boolean restore(PlayerRef who, SavedLoadout loadout) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(loadout, "loadout");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return false;
        }
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setStorageContents(
                VaultItemCodec.decode(VaultContents.of(loadout.inventory().bytes()), 36));
        inventory.setArmorContents(
                VaultItemCodec.decode(VaultContents.of(loadout.armor().bytes()), 4));
        inventory.setItemInOffHand(offhand(loadout));
        inventory.setHeldItemSlot(loadout.heldSlot());
        restoreExperience(player, loadout);
        restoreEffects(player, loadout);
        restoreGameMode(player, loadout);
        player.updateInventory();
        return true;
    }

    @Override
    public void applyGadgetHotbar(PlayerRef who, String modeName) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(modeName, "modeName");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        for (StaffSettings.GadgetSpec spec : settings.gadgets()) {
            inventory.setItem(spec.slot(), gadgetItems.build(spec, player.getUniqueId()));
        }
        applyStaffModePerks(player);
        player.updateInventory();
    }

    private void applyStaffModePerks(Player player) {
        if (settings.flightOnEnter()) {
            player.setAllowFlight(true);
            player.setFlying(true);
        }
        if (settings.nightVisionOnEnter()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, INFINITE_TICKS, 0, false, false));
        }
    }

    private static SavedLoadout emptyLoadout() {
        return new SavedLoadout(
                LoadoutBlob.empty(),
                LoadoutBlob.empty(),
                LoadoutBlob.empty(),
                0,
                0,
                0.0f,
                GameMode.SURVIVAL.name(),
                false,
                false,
                LoadoutBlob.empty(),
                false);
    }

    private static LoadoutBlob blob(ItemStack[] contents) {
        return LoadoutBlob.of(VaultItemCodec.encode(contents).payload().orElseGet(() -> new byte[0]));
    }

    private static ItemStack offhand(SavedLoadout loadout) {
        ItemStack[] decoded =
                VaultItemCodec.decode(VaultContents.of(loadout.offhand().bytes()), 1);
        ItemStack stored = decoded.length == 0 ? null : decoded[0];
        return stored == null ? new ItemStack(org.bukkit.Material.AIR) : stored;
    }

    private static void restoreExperience(Player player, SavedLoadout loadout) {
        player.setLevel(loadout.expLevel());
        player.setExp(loadout.expProgress());
    }

    private static void restoreEffects(Player player, SavedLoadout loadout) {
        player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
        StaffEffectCodec.decode(loadout.potionEffects()).forEach(player::addPotionEffect);
    }

    private static void restoreGameMode(Player player, SavedLoadout loadout) {
        GameMode mode = parseGameMode(loadout.gameMode());
        player.setGameMode(mode);
        boolean flightCapable = mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR;
        boolean allowed = flightCapable || loadout.allowFlight();
        player.setAllowFlight(allowed);
        player.setFlying(allowed && loadout.flying());
    }

    private static GameMode parseGameMode(String name) {
        try {
            return GameMode.valueOf(name);
        } catch (IllegalArgumentException unknown) {
            return GameMode.SURVIVAL;
        }
    }

    static int mainInventorySlots() {
        return MAIN_INVENTORY_SLOTS;
    }
}
