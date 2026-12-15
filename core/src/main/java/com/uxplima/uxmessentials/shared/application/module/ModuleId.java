package com.uxplima.uxmessentials.shared.application.module;

import java.util.Objects;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;

public record ModuleId(String value) {

    private static final Pattern VALID = Pattern.compile("[a-z][a-z0-9]*");

    public ModuleId {
        Objects.requireNonNull(value, "value");
        if (!VALID.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "module id must be lowercase letters/digits, starting with a letter: " + value);
        }
    }

    public static ModuleId of(String value) {
        return new ModuleId(value);
    }

    public String configRoot() {
        return "modules." + value;
    }

    public String permissionNode() {
        return SharedPermissions.module(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
