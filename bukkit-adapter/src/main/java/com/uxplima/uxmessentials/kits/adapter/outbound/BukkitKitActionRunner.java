package com.uxplima.uxmessentials.kits.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.kits.application.port.KitActionRunner;
import com.uxplima.uxmessentials.kits.domain.KitAction;
import com.uxplima.uxmessentials.kits.domain.KitActionType;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.condition.action.NameFill;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitKitActionRunner implements KitActionRunner {

    private static final long MILLIS_PER_TICK = 50L;

    private final Scheduler scheduler;
    private final KitActionEffects effects;
    private final Logger log;
    private final BedrockDetector bedrock;

    public BukkitKitActionRunner(Scheduler scheduler, Logger log, BedrockDetector bedrock) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.bedrock = Objects.requireNonNull(bedrock, "bedrock");
        this.effects = new KitActionEffects(log);
    }

    @Override
    public void run(PlayerRef who, KitDefinition kit, List<KitAction> actions) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        Objects.requireNonNull(actions, "actions");
        if (!actions.isEmpty()) {
            step(who, kit, List.copyOf(actions), 0);
        }
    }

    private void step(PlayerRef who, KitDefinition kit, List<KitAction> actions, int index) {
        if (index >= actions.size()) {
            return;
        }
        KitAction action = actions.get(index);
        if (action.type() == KitActionType.WAIT_TICKS) {
            waitThenContinue(who, kit, actions, index, action.value());
            return;
        }
        Optional<String> value = filled(action.value(), who, kit);
        if (value.isEmpty()) {
            log.warn("kit " + kit.id().value() + ": skipped " + action.type().token()
                    + " action: the name is not one an account could have");
            step(who, kit, actions, index + 1);
            return;
        }
        Runnable run = () -> {
            perform(who, kit, action.type(), value.get());
            step(who, kit, actions, index + 1);
        };
        if (isGlobal(action.type())) {
            scheduler.onGlobal(run);
        } else {
            scheduler.onEntity(who, run);
        }
    }

    private void waitThenContinue(PlayerRef who, KitDefinition kit, List<KitAction> actions, int index, String raw) {
        long ticks = parseTicks(raw);
        if (ticks <= 0L) {
            step(who, kit, actions, index + 1);
            return;
        }
        scheduler.asyncAfter(
                java.time.Duration.ofMillis(ticks * MILLIS_PER_TICK),
                () -> scheduler.onEntity(who, () -> step(who, kit, actions, index + 1)));
    }

    private void perform(PlayerRef who, KitDefinition kit, KitActionType type, String value) {
        try {
            switch (type) {
                case CONSOLE_COMMAND -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), value);
                case BROADCAST -> effects.broadcast(value);
                default -> performForPlayer(who, kit, type, value);
            }
        } catch (RuntimeException failure) {
            log.warn("kit " + kit.id().value() + ": skipped " + type.token() + " action: " + failure.getMessage());
        }
    }

    private void performForPlayer(PlayerRef who, KitDefinition kit, KitActionType type, String value) {
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null || !player.isOnline()) {
            return;
        }
        switch (type) {
            case MESSAGE -> effects.message(player, value);
            case ACTIONBAR -> effects.actionBar(player, value);
            case TITLE -> effects.title(player, value, kit.id().value());
            case SOUND -> effects.sound(player, value, kit.id().value());
            case PARTICLE -> effects.particle(player, value, kit.id().value());
            case FIREWORK -> effects.firework(player, value, kit.id().value());
            case PLAYER_COMMAND -> player.performCommand(value);
            case CLEAR_INVENTORY -> effects.clearInventory(player);
            default -> {}
        }
    }

    private static boolean isGlobal(KitActionType type) {
        return type == KitActionType.BROADCAST || type == KitActionType.CONSOLE_COMMAND;
    }

    private Optional<String> filled(String raw, PlayerRef who, KitDefinition kit) {
        return NameFill.intoConnected(raw, who.name(), bedrock.namePrefix())
                .map(line -> line.replace("%kit%", kit.id().value())
                        .replace("{kit}", kit.id().value()));
    }

    private long parseTicks(String raw) {
        try {
            return Long.parseLong(raw.strip());
        } catch (NumberFormatException notANumber) {
            log.warn("kit action wait-ticks value is not a number, skipping the wait: " + raw);
            return 0L;
        }
    }
}
