package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.command.CommandSender;

import com.uxplima.uxmessentials.shared.application.command.CommandSpec;
import com.uxplima.uxmessentials.shared.application.command.CommandSpecCatalog;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandSpecCheck {

    private static final CommandSender NOBODY = (CommandSender) Proxy.newProxyInstance(
            CommandSender.class.getClassLoader(),
            new Class<?>[] {CommandSender.class},
            (proxy, method, args) -> method.getReturnType() == boolean.class ? Boolean.FALSE : null);

    private CommandSpecCheck() {}

    public static List<String> problems(List<CommandRegistration> registrations) {
        Objects.requireNonNull(registrations, "registrations");
        List<String> problems = new ArrayList<>();
        for (CommandRegistration registration : registrations) {
            if (registration.declared()) {
                problems.addAll(problems(registration));
            }
        }
        return List.copyOf(problems);
    }

    private static List<String> problems(CommandRegistration registration) {
        String id = registration.commandId();
        Optional<CommandSpec> found = CommandSpecCatalog.find(id);
        if (found.isEmpty()) {
            return List.of("/" + registration.defaultName() + " (id " + id + ") is registered but CommandSpecCatalog"
                    + " does not list it, so the command reference leaves it out");
        }
        CommandSpec spec = found.get();
        List<String> problems = new ArrayList<>();
        if (!spec.name().equals(registration.defaultName())) {
            problems.add("/" + registration.defaultName() + " (id " + id + ") is listed in CommandSpecCatalog as /"
                    + spec.name());
        }
        List<String> unlisted = registration.defaultAliases().stream()
                .filter(alias -> !spec.aliases().contains(alias))
                .toList();
        if (!unlisted.isEmpty()) {
            problems.add("/" + spec.name() + " answers to " + String.join(", ", unlisted)
                    + ", which CommandSpecCatalog does not list");
        }
        gatedBy(registration).ifPresent(node -> {
            if (!node.equals(spec.permission())) {
                problems.add("/" + spec.name() + " is gated by " + node + " but CommandSpecCatalog says "
                        + spec.permission());
            }
        });
        return problems;
    }

    static Optional<String> gatedBy(CommandRegistration registration) {
        if (registration.build().getRequirement() instanceof Gate gate) {
            return gate.refusingNode(NOBODY);
        }
        return Optional.empty();
    }
}
