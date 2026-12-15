package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.Locale;
import java.util.Optional;

import org.bukkit.Material;

import com.uxplima.uxmessentials.shared.domain.action.ClickActionType;
import com.uxplima.uxmlib.item.SerializedItems;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClickActionValueCheck {

    private static final double FULL_PERCENT = 100.0;

    private ClickActionValueCheck() {}

    public sealed interface Result permits Result.Valid, Result.Invalid {

        static Result valid() {
            return Result.Valid.INSTANCE;
        }

        static Result invalid(String hint) {
            return new Result.Invalid(hint);
        }

        boolean isValid();

        record Valid() implements Result {
            private static final Valid INSTANCE = new Valid();

            @Override
            public boolean isValid() {
                return true;
            }
        }

        record Invalid(String hint) implements Result {
            @Override
            public boolean isValid() {
                return false;
            }
        }
    }

    public static Result check(ClickActionType type, String value) {
        return switch (type) {
            case DELAY -> nonNegativeLong(value, "delay must be a whole number of ticks, e.g. 40");
            case CHANCE -> percent(value);
            case COST -> nonNegativeNumber(value, "cost must be a number, e.g. 50");
            case RANDOM -> positiveInt(value, "random needs a positive count of the actions that follow, e.g. 3");
            case GIVE -> give(value);
            default -> Result.valid();
        };
    }

    private static Result positiveInt(String value, String hint) {
        try {
            return Integer.parseInt(value.strip()) > 0 ? Result.valid() : Result.invalid(hint);
        } catch (NumberFormatException notANumber) {
            return Result.invalid(hint);
        }
    }

    private static Result nonNegativeLong(String value, String hint) {
        try {
            return Long.parseLong(value.strip()) >= 0 ? Result.valid() : Result.invalid(hint);
        } catch (NumberFormatException notANumber) {
            return Result.invalid(hint);
        }
    }

    private static Result nonNegativeNumber(String value, String hint) {
        try {
            return Double.parseDouble(value.strip()) >= 0 ? Result.valid() : Result.invalid(hint);
        } catch (NumberFormatException notANumber) {
            return Result.invalid(hint);
        }
    }

    private static Result percent(String value) {
        String hint = "chance must be a percent from 0 to 100, e.g. 25";
        try {
            double percent = Double.parseDouble(value.strip());
            return percent >= 0 && percent <= FULL_PERCENT ? Result.valid() : Result.invalid(hint);
        } catch (NumberFormatException notANumber) {
            return Result.invalid(hint);
        }
    }

    private static Result give(String value) {
        String spec = value.strip();
        if (SerializedItems.isSerialized(spec)) {
            return Result.valid();
        }
        int colon = spec.indexOf(':');
        String name = colon < 0 ? spec : spec.substring(0, colon);
        Material material = Material.matchMaterial(name.strip().toUpperCase(Locale.ROOT));
        return material != null && material.isItem()
                ? Result.valid()
                : Result.invalid("give needs a material like DIAMOND or DIAMOND:3, or hand to capture your held item");
    }

    public static Optional<ClickActionType> parseType(String word) {
        return switch (word.strip().toLowerCase(Locale.ROOT)) {
            case "console" -> Optional.of(ClickActionType.RUN_CONSOLE);
            case "player" -> Optional.of(ClickActionType.RUN_PLAYER);
            case "player_op" -> Optional.of(ClickActionType.RUN_PLAYER_AS_OP);
            case "message" -> Optional.of(ClickActionType.MESSAGE);
            case "actionbar" -> Optional.of(ClickActionType.ACTIONBAR);
            case "title" -> Optional.of(ClickActionType.TITLE);
            case "sound" -> Optional.of(ClickActionType.SOUND);
            case "connect" -> Optional.of(ClickActionType.CONNECT);
            case "delay" -> Optional.of(ClickActionType.DELAY);
            case "random" -> Optional.of(ClickActionType.RANDOM);
            case "chance" -> Optional.of(ClickActionType.CHANCE);
            case "permission" -> Optional.of(ClickActionType.PERMISSION);
            case "condition" -> Optional.of(ClickActionType.CONDITION);
            case "cost" -> Optional.of(ClickActionType.COST);
            case "give" -> Optional.of(ClickActionType.GIVE);
            default -> Optional.empty();
        };
    }
}
