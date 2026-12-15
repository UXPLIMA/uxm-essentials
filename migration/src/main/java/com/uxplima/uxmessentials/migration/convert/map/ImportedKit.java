package com.uxplima.uxmessentials.migration.convert.map;

import java.util.Objects;

import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ImportedKit(KitDefinition definition) {

    public ImportedKit {
        Objects.requireNonNull(definition, "definition");
    }
}
