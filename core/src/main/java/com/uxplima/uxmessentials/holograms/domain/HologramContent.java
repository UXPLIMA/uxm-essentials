package com.uxplima.uxmessentials.holograms.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record HologramContent(
        HologramType type,
        List<HologramLine> lines,
        @Nullable String itemMaterial,
        @Nullable String blockData,
        @Nullable String headTexture,
        @Nullable String entityType) {

    public HologramContent {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(lines, "lines");
        lines = List.copyOf(lines);
        if (type.requiresLines() && lines.isEmpty()) {
            throw new IllegalArgumentException("a text hologram needs at least one line");
        }
        if (type == HologramType.ITEM && (itemMaterial == null || itemMaterial.isBlank())) {
            throw new IllegalArgumentException("an item hologram needs an item material");
        }
        if (type == HologramType.BLOCK && (blockData == null || blockData.isBlank())) {
            throw new IllegalArgumentException("a block hologram needs block data");
        }
        if (type == HologramType.HEAD && (headTexture == null || headTexture.isBlank())) {
            throw new IllegalArgumentException("a head hologram needs a skin texture");
        }
        if (type == HologramType.ENTITY && (entityType == null || entityType.isBlank())) {
            throw new IllegalArgumentException("an entity hologram needs an entity type");
        }
    }

    static HologramContent text(List<HologramLine> lines) {
        return new HologramContent(HologramType.TEXT, lines, null, null, null, null);
    }

    static HologramContent item(String itemMaterial) {
        return new HologramContent(
                HologramType.ITEM, List.of(), Objects.requireNonNull(itemMaterial, "itemMaterial"), null, null, null);
    }

    static HologramContent block(String blockData) {
        return new HologramContent(
                HologramType.BLOCK, List.of(), null, Objects.requireNonNull(blockData, "blockData"), null, null);
    }

    static HologramContent head(String headTexture) {
        return new HologramContent(
                HologramType.HEAD, List.of(), null, null, Objects.requireNonNull(headTexture, "headTexture"), null);
    }

    static HologramContent entity(String entityType) {
        return new HologramContent(
                HologramType.ENTITY, List.of(), null, null, null, Objects.requireNonNull(entityType, "entityType"));
    }

    HologramContent withLines(List<HologramLine> newLines) {
        return new HologramContent(type, newLines, itemMaterial, blockData, headTexture, entityType);
    }

    HologramContent withLineAppended(HologramLine line) {
        Objects.requireNonNull(line, "line");
        List<HologramLine> next = new ArrayList<>(lines);
        next.add(line);
        return new HologramContent(type, next, itemMaterial, blockData, headTexture, entityType);
    }

    HologramContent withLineReplaced(int index, HologramLine line) {
        Objects.requireNonNull(line, "line");
        requireInRange(index);
        List<HologramLine> next = new ArrayList<>(lines);
        next.set(index, line);
        return new HologramContent(type, next, itemMaterial, blockData, headTexture, entityType);
    }

    HologramContent withLineInserted(int index, HologramLine line) {
        Objects.requireNonNull(line, "line");
        if (index < 0) {
            throw new IndexOutOfBoundsException("line index must not be negative: " + index);
        }
        List<HologramLine> next = new ArrayList<>(lines);
        next.add(Math.min(index, next.size()), line);
        return new HologramContent(type, next, itemMaterial, blockData, headTexture, entityType);
    }

    HologramContent withLineRemoved(int index) {
        requireInRange(index);
        if (type.requiresLines() && lines.size() == 1) {
            throw new IllegalStateException("a text hologram must keep at least one line");
        }
        List<HologramLine> next = new ArrayList<>(lines);
        next.remove(index);
        return new HologramContent(type, next, itemMaterial, blockData, headTexture, entityType);
    }

    HologramContent asItem(String newItemMaterial) {
        Objects.requireNonNull(newItemMaterial, "newItemMaterial");
        return new HologramContent(HologramType.ITEM, lines, newItemMaterial, null, null, null);
    }

    HologramContent asBlock(String newBlockData) {
        Objects.requireNonNull(newBlockData, "newBlockData");
        return new HologramContent(HologramType.BLOCK, lines, null, newBlockData, null, null);
    }

    HologramContent asHead(String newHeadTexture) {
        Objects.requireNonNull(newHeadTexture, "newHeadTexture");
        return new HologramContent(HologramType.HEAD, lines, null, null, newHeadTexture, null);
    }

    HologramContent asEntity(String newEntityType) {
        Objects.requireNonNull(newEntityType, "newEntityType");
        return new HologramContent(HologramType.ENTITY, lines, null, null, null, newEntityType);
    }

    int lineCount() {
        return lines.size();
    }

    private void requireInRange(int index) {
        if (index < 0 || index >= lines.size()) {
            throw new IndexOutOfBoundsException("line index out of range: " + index);
        }
    }
}
