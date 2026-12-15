package com.uxplima.uxmessentials.villagers.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;

import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.villagers.adapter.outbound.PdcVillagerFlags;
import com.uxplima.uxmessentials.villagers.domain.VillagerProtectionPolicy;
import com.uxplima.uxmessentials.villagers.domain.VillagersMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VillagerProtectToggle {

    private final Scheduler scheduler;
    private final PdcVillagerFlags flags;
    private final VillagerProtectionPolicy policy;
    private final CommandFeedback feedback;

    public VillagerProtectToggle(
            Scheduler scheduler, PdcVillagerFlags flags, VillagerProtectionPolicy policy, Messages messages) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    public void toggle(Player player, PlayerRef ref, Villager villager) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ref, "ref");
        Objects.requireNonNull(villager, "villager");
        scheduler.onEntity(ref, () -> apply(player, villager));
    }

    private void apply(Player player, Villager villager) {
        boolean nowProtected = !flags.isProtected(villager);
        flags.setProtected(villager, nowProtected);
        if (nowProtected && policy.protectsDespawn(true)) {
            villager.setPersistent(true);
        }
        if (player.isOnline()) {
            feedback.send(
                    player,
                    nowProtected
                            ? VillagersMessageKey.VILLAGERS_PROTECT_ENABLED
                            : VillagersMessageKey.VILLAGERS_PROTECT_DISABLED);
        }
    }
}
