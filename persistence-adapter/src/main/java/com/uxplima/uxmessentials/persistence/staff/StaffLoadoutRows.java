package com.uxplima.uxmessentials.persistence.staff;

import static com.uxplima.uxmessentials.persistence.jooq.tables.StaffLoadout.STAFF_LOADOUT;

import java.util.Base64;

import com.uxplima.uxmessentials.persistence.jooq.tables.records.StaffLoadoutRecord;
import com.uxplima.uxmessentials.staff.domain.LoadoutBlob;
import com.uxplima.uxmessentials.staff.domain.SavedLoadout;
import org.jooq.Record;

final class StaffLoadoutRows {

    private StaffLoadoutRows() {}

    static SavedLoadout toLoadout(Record row) {
        return new SavedLoadout(
                decode(row.get(STAFF_LOADOUT.INVENTORY)),
                decode(row.get(STAFF_LOADOUT.ARMOR)),
                decode(row.get(STAFF_LOADOUT.OFFHAND)),
                row.get(STAFF_LOADOUT.HELD_SLOT),
                row.get(STAFF_LOADOUT.EXP_LEVEL),
                row.get(STAFF_LOADOUT.EXP_PROGRESS),
                row.get(STAFF_LOADOUT.GAME_MODE),
                row.get(STAFF_LOADOUT.FLYING) != 0,
                row.get(STAFF_LOADOUT.ALLOW_FLIGHT) != 0,
                decode(row.get(STAFF_LOADOUT.POTION_EFFECTS)),
                row.get(STAFF_LOADOUT.VANISHED_BEFORE) != 0);
    }

    static void apply(StaffLoadoutRecord record, String owner, String serverId, SavedLoadout loadout, long enteredAt) {
        record.setPlayer(owner)
                .setServerId(serverId)
                .setInventory(encode(loadout.inventory()))
                .setArmor(encode(loadout.armor()))
                .setOffhand(encode(loadout.offhand()))
                .setPotionEffects(encode(loadout.potionEffects()))
                .setHeldSlot(loadout.heldSlot())
                .setExpLevel(loadout.expLevel())
                .setExpProgress(loadout.expProgress())
                .setGameMode(loadout.gameMode())
                .setFlying((short) (loadout.flying() ? 1 : 0))
                .setAllowFlight((short) (loadout.allowFlight() ? 1 : 0))
                .setVanishedBefore((short) (loadout.vanishedBefore() ? 1 : 0))
                .setEnteredAt(enteredAt);
    }

    private static String encode(LoadoutBlob region) {
        return Base64.getEncoder().encodeToString(region.bytes());
    }

    private static LoadoutBlob decode(String cell) {
        if (cell.isBlank()) {
            return LoadoutBlob.empty();
        }
        return LoadoutBlob.of(Base64.getDecoder().decode(cell));
    }
}
