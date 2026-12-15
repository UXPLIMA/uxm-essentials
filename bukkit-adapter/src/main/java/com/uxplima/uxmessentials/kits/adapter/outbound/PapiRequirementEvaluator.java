package com.uxplima.uxmessentials.kits.adapter.outbound;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.kits.application.port.RequirementEvaluator;
import com.uxplima.uxmessentials.kits.domain.KitRequirement;
import com.uxplima.uxmessentials.kits.domain.RequirementOperator;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PapiRequirementEvaluator implements RequirementEvaluator {

    public static boolean isPresent() {
        return PlaceholderApiSupport.isPresent();
    }

    @Override
    public boolean passes(PlayerRef who, KitRequirement requirement) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(requirement, "requirement");
        UnaryOperator<String> resolve = PlaceholderApiSupport.valueBridge(who.uuid());
        String left = resolve.apply(requirement.left()).strip();
        String right = resolve.apply(requirement.right()).strip();
        if (left.isBlank() || right.isBlank()) {
            return false;
        }
        return compare(left, requirement.operator(), right);
    }

    private boolean compare(String left, RequirementOperator op, String right) {
        Optional<BigDecimal> leftNum = number(left);
        Optional<BigDecimal> rightNum = number(right);
        if (leftNum.isPresent() && rightNum.isPresent()) {
            return compareNumeric(leftNum.get().compareTo(rightNum.get()), op);
        }
        return switch (op) {
            case EQ -> left.equalsIgnoreCase(right);
            case NEQ -> !left.equalsIgnoreCase(right);
            case GTE, LTE, GT, LT -> false;
        };
    }

    private boolean compareNumeric(int cmp, RequirementOperator op) {
        return switch (op) {
            case EQ -> cmp == 0;
            case NEQ -> cmp != 0;
            case GTE -> cmp >= 0;
            case LTE -> cmp <= 0;
            case GT -> cmp > 0;
            case LT -> cmp < 0;
        };
    }

    private Optional<BigDecimal> number(String value) {
        try {
            return Optional.of(new BigDecimal(value));
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }
}
