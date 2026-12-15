package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.TreeType;

import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TreeCommand extends AbstractTreeCommand implements CommandRegistration {

    public TreeCommand(ItemworldServices services) {
        super(services, "tree", SubFeatureGroup.ADMIN_FUN, "Generate a tree where you are looking.");
    }

    @Override
    public List<String> aliases() {
        return List.of();
    }

    @Override
    protected Optional<TreeType> resolveType(String arg) {
        return resolve(arg);
    }

    private static Optional<TreeType> resolve(String arg) {
        Objects.requireNonNull(arg, "arg");
        String normalised = arg.toLowerCase(Locale.ROOT).replace("_", "");
        if (normalised.equals("jungle")) {
            return Optional.of(TreeType.SMALL_JUNGLE);
        }
        for (TreeType type : TreeType.values()) {
            if (type.name().toLowerCase(Locale.ROOT).replace("_", "").equals(normalised)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
