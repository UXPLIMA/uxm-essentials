package com.uxplima.uxmessentials.customcommands.domain;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record CustomCommand(
        CustomCommandId id,
        CommandLiteral literal,
        Optional<String> permission,
        Optional<String> denyMessage,
        boolean consoleAllowed,
        String description,
        Optional<String> usage,
        Duration cooldown,
        Duration warmup,
        double cost,
        List<CommandArgument> arguments,
        List<String> requirements,
        ActionChain requirementDeny,
        ActionChain actions) {

    public CustomCommand {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(literal, "literal");
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(denyMessage, "denyMessage");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(usage, "usage");
        Objects.requireNonNull(cooldown, "cooldown");
        Objects.requireNonNull(warmup, "warmup");
        Objects.requireNonNull(requirementDeny, "requirementDeny");
        Objects.requireNonNull(actions, "actions");
        if (cooldown.isNegative() || warmup.isNegative()) {
            throw new IllegalArgumentException("cooldown and warmup must not be negative");
        }
        if (cost < 0) {
            throw new IllegalArgumentException("cost must not be negative: " + cost);
        }
        arguments = List.copyOf(Objects.requireNonNull(arguments, "arguments"));
        requirements = List.copyOf(Objects.requireNonNull(requirements, "requirements"));
        List<String> problems = ArgumentList.validate(arguments);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException("invalid arguments for '" + id + "': " + String.join("; ", problems));
        }
    }

    public CustomCommand withLiteral(CommandLiteral replacement) {
        return new CustomCommand(
                id,
                replacement,
                permission,
                denyMessage,
                consoleAllowed,
                description,
                usage,
                cooldown,
                warmup,
                cost,
                arguments,
                requirements,
                requirementDeny,
                actions);
    }

    public boolean charged() {
        return cost > 0;
    }
}
