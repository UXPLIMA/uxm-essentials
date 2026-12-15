package com.uxplima.uxmessentials.persistence.runtime;

import com.uxplima.uxmessentials.shared.domain.ServerScope;
import org.jspecify.annotations.Nullable;

public final class StoredScope {

    private StoredScope() {}

    public static @Nullable ServerScope read(@Nullable String column) {
        if (column == null || !ServerScope.isScope(column.strip())) {
            return null;
        }
        return new ServerScope(column.strip());
    }

    public static @Nullable String write(@Nullable ServerScope scope) {
        return scope == null ? null : scope.value();
    }
}
