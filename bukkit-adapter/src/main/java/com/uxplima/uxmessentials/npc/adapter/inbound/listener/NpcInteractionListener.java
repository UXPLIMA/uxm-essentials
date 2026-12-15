package com.uxplima.uxmessentials.npc.adapter.inbound.listener;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.LongSupplier;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.EquipmentSlot;

import com.destroystokyo.paper.event.player.PlayerUseUnknownEntityEvent;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.uxplima.uxmessentials.npc.adapter.outbound.NpcRenderer;
import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickActionRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickCommandRunner;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.condition.action.NameFill;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NpcInteractionListener implements Listener {

    private static final String CONSOLE_PREFIX = "[console]";
    private static final String PLAYER_PREFIX = "[player]";

    private static final long MAX_TRACKED_CLICKS = 4_096L;

    private final NpcRenderer renderer;
    private final NpcRepository repository;
    private final ClickCommandRunner runner;
    private final ClickActionRunner actionRunner;
    private final Scheduler scheduler;
    private final Logger log;
    private final long cooldownMillis;
    private final LongSupplier clock;
    private final Cache<String, Long> lastClick;
    private final BedrockDetector bedrock;

    public NpcInteractionListener(
            NpcRenderer renderer,
            NpcRepository repository,
            ClickCommandRunner runner,
            ClickActionRunner actionRunner,
            Scheduler scheduler,
            Logger log,
            Duration clickCooldown,
            BedrockDetector bedrock) {
        this(
                renderer,
                repository,
                runner,
                actionRunner,
                scheduler,
                log,
                clickCooldown,
                System::currentTimeMillis,
                bedrock);
    }

    NpcInteractionListener(
            NpcRenderer renderer,
            NpcRepository repository,
            ClickCommandRunner runner,
            ClickActionRunner actionRunner,
            Scheduler scheduler,
            Logger log,
            Duration clickCooldown,
            LongSupplier clock,
            BedrockDetector bedrock) {
        this.renderer = Objects.requireNonNull(renderer, "renderer");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.runner = Objects.requireNonNull(runner, "runner");
        this.actionRunner = Objects.requireNonNull(actionRunner, "actionRunner");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.cooldownMillis =
                Objects.requireNonNull(clickCooldown, "clickCooldown").toMillis();
        this.clock = Objects.requireNonNull(clock, "clock");
        this.bedrock = Objects.requireNonNull(bedrock, "bedrock");
        this.lastClick = Caffeine.newBuilder().maximumSize(MAX_TRACKED_CLICKS).build();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onUseUnknownEntity(PlayerUseUnknownEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        String npcName = renderer.npcNameAt(event.getEntityId());
        if (npcName == null) {
            return;
        }
        Optional<Npc> found = repository.find(NpcName.of(npcName));
        if (found.isEmpty()) {
            return;
        }
        Npc npc = found.get();
        Player player = event.getPlayer();
        if (onCooldown(player, npcName, effectiveCooldownMillis(npc))) {
            return;
        }
        boolean attack = event.isAttack();
        scheduler.onEntity(BukkitRefs.toRef(player), () -> interact(player, npc, attack));
    }

    private void interact(Player player, Npc npc, boolean attack) {
        if (!attack && npc.hasClickCommand()) {
            run(player, Objects.requireNonNull(npc.clickCommand(), "clickCommand"));
        }
        if (npc.hasActions()) {
            actionRunner.run(player, npc.actions(), attack);
        }
    }

    private long effectiveCooldownMillis(Npc npc) {
        long perNpc = npc.interactionCooldownMillis();
        return perNpc > 0 ? perNpc : cooldownMillis;
    }

    private boolean onCooldown(Player player, String npcName, long effectiveMillis) {
        if (effectiveMillis <= 0) {
            return false;
        }
        String key = player.getUniqueId() + ":" + npcName;
        long now = clock.getAsLong();
        Long deadline = lastClick.getIfPresent(key);
        if (deadline != null && now < deadline) {
            return true;
        }
        lastClick.put(key, now + effectiveMillis);
        return false;
    }

    long trackedClicks() {
        long now = clock.getAsLong();
        lastClick.asMap().values().removeIf(deadline -> deadline <= now);
        lastClick.cleanUp();
        return lastClick.estimatedSize();
    }

    private void run(Player player, String rawCommand) {
        Optional<String> filled = NameFill.intoConnected(rawCommand, player.getName(), bedrock.namePrefix());
        if (filled.isEmpty()) {
            log.warn("event=npc_command_skipped player={} reason=not_an_account_name", player.getUniqueId());
            return;
        }
        String substituted = filled.get();
        String lower = substituted.toLowerCase(Locale.ROOT);
        if (lower.startsWith(CONSOLE_PREFIX)) {
            runner.runAsConsole(substituted.substring(CONSOLE_PREFIX.length()).strip());
            return;
        }
        String command = lower.startsWith(PLAYER_PREFIX)
                ? substituted.substring(PLAYER_PREFIX.length()).strip()
                : substituted.strip();
        runner.runAsPlayer(player, command);
    }
}
