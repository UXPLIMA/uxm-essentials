package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.application.command.EffectiveCommand;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CatalogBinding {

    private final Map<String, EffectiveCommand> byId;

    public CatalogBinding(Map<String, EffectiveCommand> byId) {
        this.byId = Map.copyOf(Objects.requireNonNull(byId, "byId"));
    }

    public List<CommandRegistration> apply(List<CommandRegistration> registrations) {
        Objects.requireNonNull(registrations, "registrations");
        List<CommandRegistration> result = new ArrayList<>(registrations.size());
        for (CommandRegistration registration : registrations) {
            EffectiveCommand effective = byId.get(registration.commandId());
            if (effective == null) {
                result.add(registration);
            } else if (effective.enabled()) {
                result.add(new BoundRegistration(registration, effective));
            }
        }
        return List.copyOf(result);
    }

    private record BoundRegistration(CommandRegistration delegate, EffectiveCommand effective)
            implements CommandRegistration {

        @Override
        public LiteralCommandNode<CommandSourceStack> build() {
            LiteralCommandNode<CommandSourceStack> node = delegate.build();
            return BrigadierNodes.rebindRoot(node, effective.name(), node.getCommand());
        }

        @Override
        public String description() {
            return delegate.description();
        }

        @Override
        public List<String> aliases() {
            return effective.registrationAliases();
        }

        @Override
        public String commandId() {
            return delegate.commandId();
        }

        @Override
        public String defaultName() {
            return delegate.defaultName();
        }

        @Override
        public List<String> defaultAliases() {
            return delegate.defaultAliases();
        }

        @Override
        public boolean declared() {

            return delegate.declared();
        }

        @Override
        public Optional<Command<CommandSourceStack>> guiRoot() {
            return delegate.guiRoot();
        }
    }
}
