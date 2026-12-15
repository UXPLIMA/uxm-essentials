package com.uxplima.uxmessentials.survival.domain;

import java.util.Locale;
import java.util.Objects;

public enum ToolType {
    PICKAXE,
    AXE,
    SHOVEL,
    HOE,
    SHEARS,
    SWORD,
    NONE;

    public static ToolType ofItem(String material) {
        Objects.requireNonNull(material, "material");
        String name = material.toUpperCase(Locale.ROOT);
        if (name.endsWith("_PICKAXE")) {
            return PICKAXE;
        }
        if (name.endsWith("_AXE")) {
            return AXE;
        }
        if (name.endsWith("_SHOVEL")) {
            return SHOVEL;
        }
        if (name.endsWith("_HOE")) {
            return HOE;
        }
        if (name.endsWith("_SWORD")) {
            return SWORD;
        }
        if (name.equals("SHEARS")) {
            return SHEARS;
        }
        return NONE;
    }
}
