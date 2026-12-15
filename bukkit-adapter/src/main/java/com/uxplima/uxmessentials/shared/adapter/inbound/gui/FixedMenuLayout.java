package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record FixedMenuLayout(
        int rows, Material fillerMaterial, Map<String, Integer> slots, Map<String, Material> materials) {

    public FixedMenuLayout {
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("rows must be 1..6, was " + rows);
        }
        Objects.requireNonNull(fillerMaterial, "fillerMaterial");
        slots = Map.copyOf(Objects.requireNonNull(slots, "slots"));
        materials = Map.copyOf(Objects.requireNonNull(materials, "materials"));
    }

    public int slot(String element) {
        Integer value = slots.get(Objects.requireNonNull(element, "element"));
        if (value == null) {
            throw new IllegalArgumentException("no slot configured for element " + element);
        }
        return value;
    }

    public Material material(String element) {
        Material value = materials.get(Objects.requireNonNull(element, "element"));
        if (value == null) {
            throw new IllegalArgumentException("no material configured for element " + element);
        }
        return value;
    }

    public static Builder builder(int rows, Material fillerMaterial) {
        return new Builder(rows, fillerMaterial);
    }

    public static final class Builder {

        private final int rows;
        private final Material fillerMaterial;
        private final Map<String, Integer> slots = new LinkedHashMap<>();
        private final Map<String, Material> materials = new LinkedHashMap<>();

        private Builder(int rows, Material fillerMaterial) {
            this.rows = rows;
            this.fillerMaterial = Objects.requireNonNull(fillerMaterial, "fillerMaterial");
        }

        public Builder element(String name, int slot, Material material) {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(material, "material");
            slots.put(name, slot);
            materials.put(name, material);
            return this;
        }

        public Builder slotOnly(String name, int slot) {
            slots.put(Objects.requireNonNull(name, "name"), slot);
            return this;
        }

        public FixedMenuLayout build() {
            return new FixedMenuLayout(rows, fillerMaterial, slots, materials);
        }
    }
}
