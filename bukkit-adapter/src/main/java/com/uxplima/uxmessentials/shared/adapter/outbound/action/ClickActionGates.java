package com.uxplima.uxmessentials.shared.adapter.outbound.action;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.UnaryOperator;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.application.port.ClickActionEconomy;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.condition.Comparison;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class ClickActionGates {

    private static final double FULL_PERCENT = 100.0;

    private final Permissions permissions;
    private final Optional<ClickActionEconomy> economy;
    private final CommandFeedback feedback;
    private final MessageKey costDeniedKey;
    private final Logger log;

    ClickActionGates(
            Permissions permissions,
            Optional<ClickActionEconomy> economy,
            CommandFeedback feedback,
            MessageKey costDeniedKey,
            Logger log) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
        this.costDeniedKey = Objects.requireNonNull(costDeniedKey, "costDeniedKey");
        this.log = Objects.requireNonNull(log, "log");
    }

    enum Verdict {
        PASS,
        DENY
    }

    Verdict chance(String value) {
        Double percent = parsePercent(value);
        if (percent == null) {
            log.warn("event=click_action_bad_chance value={}", value);
            return Verdict.PASS;
        }
        double roll = ThreadLocalRandom.current().nextDouble(FULL_PERCENT);
        return roll < percent ? Verdict.PASS : Verdict.DENY;
    }

    Verdict permission(Player viewer, String node) {
        String trimmed = node.strip();
        if (trimmed.isEmpty()) {
            log.warn("event=click_action_bad_permission value={}", node);
            return Verdict.PASS;
        }
        return permissions.has(BukkitRefs.toRef(viewer), trimmed) ? Verdict.PASS : Verdict.DENY;
    }

    Verdict condition(Player viewer, String value) {
        Comparison.ParsedComparison parsed;
        try {
            parsed = Comparison.parse(value);
        } catch (IllegalArgumentException malformed) {
            log.warn("event=click_action_bad_condition value={}", value);
            return Verdict.PASS;
        }
        UnaryOperator<String> bridge = PlaceholderApiSupport.valueBridge(viewer.getUniqueId());
        boolean satisfied = parsed.comparison().test(bridge.apply(parsed.left()), bridge.apply(parsed.right()));
        return satisfied ? Verdict.PASS : Verdict.DENY;
    }

    Verdict cost(Player viewer, String value) {
        BigDecimal amount = parseAmount(value);
        if (amount == null) {
            log.warn("event=click_action_bad_cost value={}", value);
            return Verdict.PASS;
        }
        if (economy.isEmpty()) {
            log.warn("event=click_action_cost_no_economy value={}", value);
            return Verdict.PASS;
        }
        if (economy.get().withdraw(BukkitRefs.toRef(viewer), amount, "default")) {
            return Verdict.PASS;
        }
        feedback.send(viewer, costDeniedKey, Map.of("amount", amount.toPlainString()));
        return Verdict.DENY;
    }

    private static @Nullable Double parsePercent(String value) {
        try {
            return Double.parseDouble(value.strip());
        } catch (NumberFormatException notANumber) {
            return null;
        }
    }

    private static @Nullable BigDecimal parseAmount(String value) {
        try {
            BigDecimal amount = new BigDecimal(value.strip());
            return amount.signum() < 0 ? null : amount;
        } catch (NumberFormatException notANumber) {
            return null;
        }
    }
}
