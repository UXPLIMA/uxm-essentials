package com.uxplima.uxmessentials.vote.adapter.outbound;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.RewardApplier;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.QueuedReward;
import com.uxplima.uxmessentials.vote.domain.reward.ItemReward;
import com.uxplima.uxmessentials.vote.domain.reward.RewardGrant;
import com.uxplima.uxmlib.condition.action.NameFill;
import com.uxplima.uxmlib.item.ItemBuilder;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitRewardApplier implements RewardApplier {

    private final VoteRepository repository;
    private final BukkitRewardDispatcher dispatcher;
    private final Scheduler scheduler;
    private final int offlineLimit;
    private final MiniMessage miniMessage;
    private final Logger log;

    public BukkitRewardApplier(
            VoteRepository repository,
            BukkitRewardDispatcher dispatcher,
            Scheduler scheduler,
            int offlineLimit,
            Logger log) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.offlineLimit = offlineLimit;
        this.log = Objects.requireNonNull(log, "log");
        this.miniMessage = MiniMessage.miniMessage();
    }

    @Override
    public void apply(PlayerRef voter, boolean online, RewardGrant grant) {
        Objects.requireNonNull(voter, "voter");
        Objects.requireNonNull(grant, "grant");
        if (online) {
            applyOnline(voter, grant);
        } else {
            queueOffline(voter, grant);
        }
    }

    @Override
    public void queueAll(PlayerRef voter, List<RewardGrant> grants, Runnable afterQueued) {
        Objects.requireNonNull(voter, "voter");
        Objects.requireNonNull(afterQueued, "afterQueued");
        List<RewardGrant> safeGrants = List.copyOf(grants);
        scheduler.async(() -> {
            try {
                safeGrants.forEach(grant -> store(voter, grant));
            } finally {
                afterQueued.run();
            }
        });
    }

    private void queueOffline(PlayerRef voter, RewardGrant grant) {
        if (grant.commands().isEmpty()) {
            return;
        }
        scheduler.async(() -> store(voter, grant));
    }

    private void store(PlayerRef voter, RewardGrant grant) {
        if (grant.commands().isEmpty()) {
            return;
        }
        if (offlineLimit > 0 && repository.queuedCount(voter) >= offlineLimit) {
            log.debug(
                    "event=vote_offline_reward_capped player={} limit={}",
                    voter.name(),
                    Integer.toString(offlineLimit));
            return;
        }
        repository.enqueue(new QueuedReward(voter, grant.commands(), Instant.now()));
    }

    private void applyOnline(PlayerRef voter, RewardGrant grant) {
        dispatcher.dispatch(grant.commands(), voter.name());
        broadcast(grant, voter.name());
        scheduler.onEntity(voter, () -> deliverLiveTo(voter, grant));
    }

    private void deliverLiveTo(PlayerRef voter, RewardGrant grant) {
        @Nullable Player player = Bukkit.getPlayer(voter.uuid());
        if (player == null) {
            return;
        }
        for (String line : grant.messages()) {
            render(line, voter.name()).ifPresent(player::sendMessage);
        }
        for (ItemReward item : grant.items()) {
            giveOrDrop(player, item);
        }
    }

    private void broadcast(RewardGrant grant, String voterName) {
        if (grant.broadcasts().isEmpty()) {
            return;
        }
        for (String line : grant.broadcasts()) {
            Optional<Component> rendered = render(line, voterName);
            if (rendered.isEmpty()) {
                continue;
            }
            Component component = rendered.get();
            scheduler.onGlobal(() -> {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    online.sendMessage(component);
                }
            });
        }
    }

    private void giveOrDrop(Player player, ItemReward item) {
        @Nullable ItemStack stack = build(item);
        if (stack == null) {
            return;
        }
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(stack);
        overflow.values().forEach(extra -> player.getWorld().dropItemNaturally(player.getLocation(), extra));
    }

    private @Nullable ItemStack build(ItemReward item) {
        @Nullable Material material = Material.matchMaterial(item.material().toUpperCase(Locale.ROOT));
        if (material == null || material.isAir()) {
            log.warn("event=vote_reward_item_skipped reason=unknown_material material={}", item.material());
            return null;
        }
        ItemBuilder builder = ItemBuilder.of(material);
        item.name().ifPresent(name -> builder.name(miniMessage.deserialize(name)));
        if (!item.lore().isEmpty()) {
            builder.lore(item.lore().stream().map(miniMessage::deserialize).toList());
        }
        ItemStack stack = builder.build();
        stack.setAmount(item.amount());
        return stack;
    }

    private Optional<Component> render(String line, String voterName) {
        Optional<String> filled = NameFill.into(line, voterName);
        if (filled.isEmpty()) {
            log.warn("event=vote_reward_line_skipped player={} reason=not_an_account_name", voterName);
        }
        return filled.map(miniMessage::deserialize);
    }
}
