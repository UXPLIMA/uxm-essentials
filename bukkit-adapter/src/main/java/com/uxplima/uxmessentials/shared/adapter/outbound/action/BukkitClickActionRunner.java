package com.uxplima.uxmessentials.shared.adapter.outbound.action;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;

import com.google.common.base.Splitter;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRegistryKeys;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickActionGates.Verdict;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.BuiltinTokens;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.application.port.ClickActionEconomy;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.action.ClickAction;
import com.uxplima.uxmessentials.shared.domain.action.ClickActionType;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.condition.action.NameFill;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitClickActionRunner implements ClickActionRunner {

    private static final String CONSOLE_PREFIX = "[console]";
    private static final String PLAYER_PREFIX = "[player]";
    private static final long MILLIS_PER_TICK = 50L;

    private final ClickCommandRunner commandRunner;
    private final ServerConnector connector;
    private final Scheduler scheduler;
    private final ClickActionGates gates;
    private final ClickActionGifts gifts;
    private final Logger log;

    private final IntUnaryOperator pickOffset;

    private final BedrockDetector bedrock;

    public BukkitClickActionRunner(
            ClickCommandRunner commandRunner,
            ServerConnector connector,
            Scheduler scheduler,
            Permissions permissions,
            Optional<ClickActionEconomy> economy,
            Messages messages,
            MessageKey costDeniedKey,
            Function<String, Optional<ItemStack>> serializedResolver,
            Logger log,
            BedrockDetector bedrock) {
        this(
                commandRunner,
                connector,
                scheduler,
                permissions,
                economy,
                messages,
                costDeniedKey,
                serializedResolver,
                log,
                ThreadLocalRandom.current()::nextInt,
                bedrock);
    }

    BukkitClickActionRunner(
            ClickCommandRunner commandRunner,
            ServerConnector connector,
            Scheduler scheduler,
            Permissions permissions,
            Optional<ClickActionEconomy> economy,
            Messages messages,
            MessageKey costDeniedKey,
            Function<String, Optional<ItemStack>> serializedResolver,
            Logger log,
            IntUnaryOperator pickOffset,
            BedrockDetector bedrock) {
        this.commandRunner = Objects.requireNonNull(commandRunner, "commandRunner");
        this.connector = Objects.requireNonNull(connector, "connector");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.pickOffset = Objects.requireNonNull(pickOffset, "pickOffset");
        this.bedrock = Objects.requireNonNull(bedrock, "bedrock");
        this.gates = new ClickActionGates(
                Objects.requireNonNull(permissions, "permissions"),
                Objects.requireNonNull(economy, "economy"),
                new CommandFeedback(Objects.requireNonNull(messages, "messages")),
                Objects.requireNonNull(costDeniedKey, "costDeniedKey"),
                log);
        this.gifts = new ClickActionGifts(Objects.requireNonNull(serializedResolver, "serializedResolver"), log);
    }

    @Override
    public void run(Player viewer, List<ClickAction> actions, boolean attack) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(actions, "actions");
        List<ClickAction> matching = new ArrayList<>();
        for (ClickAction action : actions) {
            if (action.trigger().matches(attack)) {
                matching.add(action);
            }
        }
        runFrom(viewer, List.copyOf(matching), 0);
    }

    private void runFrom(Player viewer, List<ClickAction> actions, int index) {
        for (int at = index; at < actions.size(); at++) {
            ClickAction action = actions.get(at);
            if (action.type() == ClickActionType.RANDOM) {
                int present = Math.min(Math.max(groupCount(action.value()), 0), actions.size() - (at + 1));
                int afterGroup = (at + 1) + present;
                if (present > 0) {
                    int chosen = (at + 1) + boundedPick(present);
                    if (step(viewer, actions, chosen, afterGroup) != Step.CONTINUE) {
                        return;
                    }
                }
                at = afterGroup - 1;
                continue;
            }
            if (step(viewer, actions, at, at + 1) != Step.CONTINUE) {
                return;
            }
        }
    }

    private enum Step {
        CONTINUE,
        STOP,
        PARKED
    }

    private Step step(Player viewer, List<ClickAction> actions, int at, int continueIndex) {
        ClickAction action = actions.get(at);
        return switch (action.type()) {
            case DELAY -> {
                delayThenContinue(viewer, actions, continueIndex, action.value());
                yield Step.PARKED;
            }
            case CHANCE, PERMISSION, CONDITION, COST ->
                gate(viewer, action) == Verdict.DENY ? Step.STOP : Step.CONTINUE;
            case RANDOM -> Step.CONTINUE;
            default -> {
                effect(viewer, action);
                yield Step.CONTINUE;
            }
        };
    }

    private Verdict gate(Player viewer, ClickAction action) {
        try {
            return switch (action.type()) {
                case CHANCE -> gates.chance(action.value());
                case PERMISSION -> gates.permission(viewer, action.value());
                case CONDITION -> gates.condition(viewer, action.value());
                case COST -> gates.cost(viewer, action.value());
                default -> Verdict.PASS;
            };
        } catch (RuntimeException failure) {
            log.warn(
                    "event=click_action_gate_failed type={} value={}",
                    action.type().name(),
                    action.value());
            return Verdict.DENY;
        }
    }

    private void delayThenContinue(Player viewer, List<ClickAction> actions, int resumeIndex, String raw) {
        long ticks = parseTicks(raw);
        if (ticks <= 0L) {
            runFrom(viewer, actions, resumeIndex);
            return;
        }
        var ref = BukkitRefs.toRef(viewer);
        scheduler.asyncAfter(
                Duration.ofMillis(ticks * MILLIS_PER_TICK),
                () -> scheduler.onEntity(ref, () -> resume(ref, actions, resumeIndex)));
    }

    private void resume(PlayerRef ref, List<ClickAction> actions, int index) {
        Player viewer = org.bukkit.Bukkit.getPlayer(ref.uuid());
        if (viewer == null || !viewer.isOnline()) {
            return;
        }
        runFrom(viewer, actions, index);
    }

    private void effect(Player viewer, ClickAction action) {
        try {
            dispatch(viewer, action);
        } catch (RuntimeException failure) {
            log.warn("event=click_action_failed type={} value={}", action.type().name(), action.value());
        }
    }

    private void dispatch(Player viewer, ClickAction action) {
        Optional<String> filled = NameFill.intoConnected(action.value(), viewer.getName(), bedrock.namePrefix());
        if (filled.isEmpty()) {
            log.warn(
                    "event=click_action_skipped type={} player={} reason=not_an_account_name",
                    action.type().name(),
                    viewer.getUniqueId());
            return;
        }
        String value = filled.get();
        switch (action.type()) {
            case RUN_CONSOLE -> runConsole(value);
            case RUN_PLAYER -> commandRunner.runAsPlayer(viewer, stripPrefix(value));
            case RUN_PLAYER_AS_OP -> commandRunner.runAsPlayerOp(viewer, stripPrefix(value));
            case MESSAGE -> viewer.sendMessage(component(viewer, value));
            case ACTIONBAR -> viewer.sendActionBar(component(viewer, value));
            case TITLE -> showTitle(viewer, value);
            case SOUND -> playSound(viewer, value);
            case CONNECT -> connector.connect(viewer, value.strip());
            case GIVE -> gifts.give(viewer, value);
            default -> {}
        }
    }

    private long parseTicks(String raw) {
        try {
            return Long.parseLong(raw.strip());
        } catch (NumberFormatException notANumber) {
            log.warn("event=click_action_bad_delay value={}", raw);
            return 0L;
        }
    }

    private int groupCount(String raw) {
        try {
            return Integer.parseInt(raw.strip());
        } catch (NumberFormatException notANumber) {
            log.warn("event=click_action_bad_random value={}", raw);
            return 0;
        }
    }

    private int boundedPick(int bound) {
        int picked = pickOffset.applyAsInt(bound);
        return Math.floorMod(picked, bound);
    }

    private void runConsole(String value) {
        commandRunner.runAsConsole(stripPrefix(value));
    }

    private void showTitle(Player viewer, String value) {
        TitleSpec spec = TitleSpec.parse(value);
        Component title = component(viewer, spec.title());
        Component subtitle = spec.subtitle().isEmpty() ? Component.empty() : component(viewer, spec.subtitle());
        Title.Times times = Title.Times.times(
                Duration.ofMillis(spec.fadeInTicks() * MILLIS_PER_TICK),
                Duration.ofMillis(spec.stayTicks() * MILLIS_PER_TICK),
                Duration.ofMillis(spec.fadeOutTicks() * MILLIS_PER_TICK));
        viewer.showTitle(Title.title(title, subtitle, times));
    }

    private void playSound(Player viewer, String value) {
        SoundSpec spec = SoundSpec.parse(value);
        Sound sound = BukkitRegistryKeys.resolveSound(spec.key());
        if (sound == null) {
            log.warn("event=click_action_unknown_sound value={}", value);
            return;
        }
        viewer.playSound(
                Objects.requireNonNull(viewer.getLocation(), "viewer location"), sound, spec.volume(), spec.pitch());
    }

    private static Component component(Player viewer, String source) {
        String withTokens = BuiltinTokens.apply(viewer, HudText.lineFor(viewer.getUniqueId(), source));
        return HudText.render(viewer.getUniqueId(), withTokens);
    }

    private static String stripPrefix(String value) {
        String stripped = value.strip();
        String lower = stripped.toLowerCase(Locale.ROOT);
        if (lower.startsWith(CONSOLE_PREFIX)) {
            return stripped.substring(CONSOLE_PREFIX.length()).strip();
        }
        if (lower.startsWith(PLAYER_PREFIX)) {
            return stripped.substring(PLAYER_PREFIX.length()).strip();
        }
        return stripped;
    }

    record TitleSpec(String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {

        private static final int DEFAULT_FADE_IN = 10;
        private static final int DEFAULT_STAY = 70;
        private static final int DEFAULT_FADE_OUT = 20;

        static TitleSpec parse(String value) {
            int firstBar = value.indexOf('|');
            if (firstBar < 0) {
                return new TitleSpec(value, "", DEFAULT_FADE_IN, DEFAULT_STAY, DEFAULT_FADE_OUT);
            }
            String title = value.substring(0, firstBar);
            String rest = value.substring(firstBar + 1);
            List<String> parts = new ArrayList<>(Splitter.on('|').splitToList(rest));
            if (parts.size() >= 4) {
                Integer fadeOut = trailingInt(parts);
                Integer stay = trailingInt(parts);
                Integer fadeIn = trailingInt(parts);
                if (fadeIn != null && stay != null && fadeOut != null) {
                    return new TitleSpec(title, String.join("|", parts), fadeIn, stay, fadeOut);
                }
            }
            return new TitleSpec(title, rest, DEFAULT_FADE_IN, DEFAULT_STAY, DEFAULT_FADE_OUT);
        }

        private static @Nullable Integer trailingInt(List<String> parts) {
            if (parts.isEmpty()) {
                return null;
            }
            try {
                int parsed = Integer.parseInt(parts.get(parts.size() - 1).strip());
                if (parsed < 0) {
                    return null;
                }
                parts.remove(parts.size() - 1);
                return parsed;
            } catch (NumberFormatException notANumber) {
                return null;
            }
        }
    }

    record SoundSpec(String key, float volume, float pitch) {

        static SoundSpec parse(String value) {
            List<String> parts = new ArrayList<>(Splitter.on(':').trimResults().splitToList(value));
            Float last = trailingFloat(parts);
            if (last == null) {
                return new SoundSpec(String.join(":", parts), 1.0f, 1.0f);
            }
            Float secondLast = trailingFloat(parts);
            if (secondLast == null) {
                return new SoundSpec(String.join(":", parts), last, 1.0f);
            }
            return new SoundSpec(String.join(":", parts), secondLast, last);
        }

        private static @Nullable Float trailingFloat(List<String> parts) {
            if (parts.size() <= 1) {
                return null;
            }
            String last = parts.get(parts.size() - 1);
            try {
                float parsed = Float.parseFloat(last);
                parts.remove(parts.size() - 1);
                return parsed;
            } catch (NumberFormatException notANumber) {
                return null;
            }
        }
    }
}
