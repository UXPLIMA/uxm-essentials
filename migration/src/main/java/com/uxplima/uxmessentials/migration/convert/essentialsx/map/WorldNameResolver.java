package com.uxplima.uxmessentials.migration.convert.essentialsx.map;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
@FunctionalInterface
public interface WorldNameResolver {

    Optional<WorldRef> resolve(String name);
}
