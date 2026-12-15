package com.uxplima.uxmessentials.npc.adapter.inbound.gui;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.adapter.inbound.command.ClickActionValueCheck;
import com.uxplima.uxmessentials.shared.domain.action.ClickAction;
import com.uxplima.uxmessentials.shared.domain.action.ClickActionType;
import com.uxplima.uxmessentials.shared.domain.action.ClickTrigger;
import org.jspecify.annotations.Nullable;

final class NpcActionLines {

    private NpcActionLines() {}

    static String render(ClickAction action) {
        Objects.requireNonNull(action, "action");
        return triggerWord(action.trigger()) + " " + typeWord(action.type()) + " " + action.value();
    }

    static List<String> render(List<ClickAction> actions) {
        return actions.stream().map(NpcActionLines::render).toList();
    }

    static Optional<ClickAction> parse(String line) {
        Objects.requireNonNull(line, "line");
        String[] parts = line.strip().split("\\s+", 3);
        if (parts.length < 3) {
            return Optional.empty();
        }
        ClickTrigger trigger = parseTrigger(parts[0]);
        Optional<ClickActionType> type = ClickActionValueCheck.parseType(parts[1]);
        if (trigger == null || type.isEmpty()) {
            return Optional.empty();
        }
        String value = parts[2];
        if (ClickActionValueCheck.check(type.get(), value) instanceof ClickActionValueCheck.Result.Invalid) {
            return Optional.empty();
        }
        return Optional.of(new ClickAction(trigger, type.get(), value));
    }

    private static String triggerWord(ClickTrigger trigger) {
        return switch (trigger) {
            case LEFT_CLICK -> "left";
            case RIGHT_CLICK -> "right";
            case ANY -> "any";
        };
    }

    private static @Nullable ClickTrigger parseTrigger(String word) {
        return switch (word.strip().toLowerCase(Locale.ROOT)) {
            case "left" -> ClickTrigger.LEFT_CLICK;
            case "right" -> ClickTrigger.RIGHT_CLICK;
            case "any" -> ClickTrigger.ANY;
            default -> null;
        };
    }

    private static String typeWord(ClickActionType type) {
        return switch (type) {
            case RUN_CONSOLE -> "console";
            case RUN_PLAYER -> "player";
            case RUN_PLAYER_AS_OP -> "player_op";
            case MESSAGE -> "message";
            case ACTIONBAR -> "actionbar";
            case TITLE -> "title";
            case SOUND -> "sound";
            case CONNECT -> "connect";
            case DELAY -> "delay";
            case RANDOM -> "random";
            case CHANCE -> "chance";
            case PERMISSION -> "permission";
            case CONDITION -> "condition";
            case COST -> "cost";
            case GIVE -> "give";
        };
    }
}
