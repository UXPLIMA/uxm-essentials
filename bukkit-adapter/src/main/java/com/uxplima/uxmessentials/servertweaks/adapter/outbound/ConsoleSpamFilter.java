package com.uxplima.uxmessentials.servertweaks.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.servertweaks.domain.ConsoleFilterPolicy;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.filter.AbstractFilter;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ConsoleSpamFilter extends AbstractFilter {

    private final ConsoleFilterPolicy policy;

    public ConsoleSpamFilter(ConsoleFilterPolicy policy) {
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    @Override
    public Result filter(LogEvent event) {
        String line = event.getMessage().getFormattedMessage();
        return line != null && policy.shouldSuppress(line) ? Result.DENY : Result.NEUTRAL;
    }
}
