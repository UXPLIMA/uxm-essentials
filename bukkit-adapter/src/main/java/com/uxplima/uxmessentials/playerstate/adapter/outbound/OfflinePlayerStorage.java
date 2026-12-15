package com.uxplima.uxmessentials.playerstate.adapter.outbound;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata.ContainerLayout;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata.OfflineSnapshot;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata.SaveOutcome;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata.SaveResult;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public interface OfflinePlayerStorage {

    OfflineSnapshot<ItemStack> read(UUID player, ContainerLayout layout);

    SaveResult save(
            UUID player,
            ContainerLayout layout,
            OfflineSnapshot<ItemStack> base,
            Map<Integer, @Nullable ItemStack> changes,
            Predicate<Set<Integer>> partly);

    static OfflinePlayerStorage unavailable() {
        return new OfflinePlayerStorage() {
            @Override
            public OfflineSnapshot<ItemStack> read(UUID player, ContainerLayout layout) {
                return OfflineSnapshot.unreadable(SaveOutcome.UNAVAILABLE, new ItemStack[0]);
            }

            @Override
            public SaveResult save(
                    UUID player,
                    ContainerLayout layout,
                    OfflineSnapshot<ItemStack> base,
                    Map<Integer, @Nullable ItemStack> changes,
                    Predicate<Set<Integer>> partly) {
                return SaveResult.of(SaveOutcome.UNAVAILABLE);
            }
        };
    }
}
