package com.uxplima.uxmessentials.shared.application.command;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public final class CommandSpecCatalog {

    private static final List<CommandSpec> ALL = Stream.of(
                    SharedCommandSpecs.all(),
                    TeleportCommandSpecs.all(),
                    DestinationCommandSpecs.all(),
                    EconomyCommandSpecs.all(),
                    EnforcementCommandSpecs.all(),
                    SocialCommandSpecs.all(),
                    PlayerstateCommandSpecs.all(),
                    ItemworldCommandSpecs.all(),
                    ContentCommandSpecs.all())
            .flatMap(List::stream)
            .toList();

    private CommandSpecCatalog() {}

    public static List<CommandSpec> all() {
        return ALL;
    }

    public static List<String> areas() {
        List<String> areas = new ArrayList<>(
                ALL.stream().map(CommandSpec::area).distinct().sorted().toList());
        if (areas.remove("shared")) {
            areas.addFirst("shared");
        }
        return List.copyOf(areas);
    }

    public static List<CommandSpec> forArea(String area) {
        Objects.requireNonNull(area, "area");
        return ALL.stream()
                .filter(spec -> spec.area().equals(area))
                .sorted(Comparator.comparing(CommandSpec::name))
                .toList();
    }

    public static Optional<CommandSpec> find(String id) {
        Objects.requireNonNull(id, "id");
        return ALL.stream().filter(spec -> spec.id().equals(id)).findFirst();
    }
}
