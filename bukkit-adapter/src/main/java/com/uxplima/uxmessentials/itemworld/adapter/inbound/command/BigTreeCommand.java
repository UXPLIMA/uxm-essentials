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
public final class BigTreeCommand extends AbstractTreeCommand implements CommandRegistration {

    public BigTreeCommand(ItemworldServices services) {
        super(services, "bigtree", SubFeatureGroup.ADMIN_FUN, "Generate a large tree where you are looking.");
    }

    @Override
    public List<String> aliases() {
        return List.of("largetree");
    }

    @Override
    protected Optional<TreeType> resolveType(String arg) {
        return resolve(arg);
    }

    static Optional<TreeType> resolve(String arg) {
        Objects.requireNonNull(arg, "arg");
        String normalised = arg.toLowerCase(Locale.ROOT).replace("_", "");
        switch (normalised) {
            case "tree", "oak" -> {
                return Optional.of(TreeType.BIG_TREE);
            }
            case "jungle" -> {
                return Optional.of(TreeType.JUNGLE);
            }
            case "redwood", "spruce", "megaredwood" -> {
                return Optional.of(TreeType.MEGA_REDWOOD);
            }
            case "darkoak" -> {
                return Optional.of(TreeType.DARK_OAK);
            }
            default -> {
                /* fall through to the enum-name match below */
            }
        }
        for (TreeType type : TreeType.values()) {
            if (type.name().toLowerCase(Locale.ROOT).replace("_", "").equals(normalised)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
