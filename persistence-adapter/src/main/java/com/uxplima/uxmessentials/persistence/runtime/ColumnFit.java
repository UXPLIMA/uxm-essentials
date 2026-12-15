package com.uxplima.uxmessentials.persistence.runtime;

import java.util.Objects;
import java.util.regex.Pattern;

import org.jooq.Field;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ColumnFit {

    private static final Pattern UUID_TEXT =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private ColumnFit() {}

    public static String fit(Field<String> column, String value) {
        Objects.requireNonNull(column, "column");
        Objects.requireNonNull(value, "value");
        int length = column.getDataType().length();
        return length > 0 && value.length() > length ? value.substring(0, length) : value;
    }

    public static String name(Field<String> column, String name) {
        Objects.requireNonNull(name, "name");
        return isUuid(name) ? "" : fit(column, name.strip());
    }

    public static boolean isUuid(String name) {
        return UUID_TEXT.matcher(Objects.requireNonNull(name, "name").strip()).matches();
    }
}
