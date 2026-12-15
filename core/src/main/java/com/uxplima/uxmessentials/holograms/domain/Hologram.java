package com.uxplima.uxmessentials.holograms.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.LocalServer;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import com.uxplima.uxmessentials.shared.domain.action.ClickAction;
import org.jspecify.annotations.Nullable;

public record Hologram(
        HologramName name,
        Position location,
        HologramContent content,
        Appearance appearance,
        Visibility visibility,
        Rotation rotation,
        int refreshIntervalTicks,
        Instant createdAt,
        @Nullable String linkedNpcName,
        @Nullable String clickCommand,
        @Nullable LeaderboardSpec leaderboard,
        @Nullable List<HologramPage> pages,
        boolean growUp,
        List<ClickAction> actions,
        @Nullable ServerScope scope) {

    public static final int STATIC = 0;

    public static final int MAX_PAGES = 32;

    public static final int MAX_ACTIONS = 32;

    public Hologram {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(appearance, "appearance");
        Objects.requireNonNull(visibility, "visibility");
        Objects.requireNonNull(rotation, "rotation");
        Objects.requireNonNull(createdAt, "createdAt");
        if (refreshIntervalTicks < 0) {
            throw new IllegalArgumentException("refreshIntervalTicks must not be negative: " + refreshIntervalTicks);
        }
        if (pages != null) {
            pages = List.copyOf(pages);
            if (pages.size() < 2) {
                throw new IllegalArgumentException("a multi-page hologram needs at least two pages");
            }
            if (pages.size() > MAX_PAGES) {
                throw new IllegalArgumentException("a hologram may not exceed " + MAX_PAGES + " pages");
            }
        }
        actions = actions == null ? List.of() : List.copyOf(actions);
        if (actions.size() > MAX_ACTIONS) {
            throw new IllegalArgumentException("a hologram may not exceed " + MAX_ACTIONS + " actions");
        }
    }

    public Hologram(
            HologramName name,
            Position location,
            HologramType type,
            List<HologramLine> lines,
            @Nullable String itemMaterial,
            @Nullable String blockData,
            @Nullable String headTexture,
            @Nullable String entityType,
            Appearance appearance,
            Visibility visibility,
            Rotation rotation,
            int refreshIntervalTicks,
            Instant createdAt) {
        this(
                name,
                location,
                new HologramContent(type, lines, itemMaterial, blockData, headTexture, entityType),
                appearance,
                visibility,
                rotation,
                refreshIntervalTicks,
                createdAt,
                null,
                null,
                null,
                null,
                false,
                List.of(),
                null);
    }

    public static Hologram create(HologramName name, Position location, List<HologramLine> lines, Instant createdAt) {
        return fresh(name, location, HologramContent.text(lines), createdAt);
    }

    public static Hologram createItem(HologramName name, Position location, String itemMaterial, Instant createdAt) {
        return fresh(name, location, HologramContent.item(itemMaterial), createdAt);
    }

    public static Hologram createBlock(HologramName name, Position location, String blockData, Instant createdAt) {
        return fresh(name, location, HologramContent.block(blockData), createdAt);
    }

    public static Hologram createHead(HologramName name, Position location, String headTexture, Instant createdAt) {
        return fresh(name, location, HologramContent.head(headTexture), createdAt);
    }

    public static Hologram createEntity(HologramName name, Position location, String entityType, Instant createdAt) {
        return fresh(name, location, HologramContent.entity(entityType), createdAt);
    }

    private static Hologram fresh(HologramName name, Position location, HologramContent content, Instant createdAt) {
        return new Hologram(
                name,
                location,
                content,
                Appearance.defaults(),
                Visibility.everyone(),
                Rotation.NONE,
                STATIC,
                createdAt,
                null,
                null,
                null,
                null,
                false,
                List.of(),
                null);
    }

    public HologramType type() {
        return content.type();
    }

    public List<HologramLine> lines() {
        return content.lines();
    }

    public @Nullable String itemMaterial() {
        return content.itemMaterial();
    }

    public @Nullable String blockData() {
        return content.blockData();
    }

    public @Nullable String headTexture() {
        return content.headTexture();
    }

    public @Nullable String entityType() {
        return content.entityType();
    }

    public int lineCount() {
        return content.lineCount();
    }

    public boolean refreshes() {
        return refreshIntervalTicks > STATIC;
    }

    public boolean shownOn(LocalServer local) {
        return local.covers(scope);
    }

    public boolean isLinked() {
        return linkedNpcName != null;
    }

    public boolean isMultiPage() {
        return pages != null;
    }

    public int pageCount() {
        return pages == null ? 1 : pages.size();
    }

    public List<HologramLine> pageLines(int index) {
        if (pages == null) {
            if (index != 0) {
                throw new IndexOutOfBoundsException("page index out of range: " + index);
            }
            return lines();
        }
        if (index < 0 || index >= pages.size()) {
            throw new IndexOutOfBoundsException("page index out of range: " + index);
        }
        return pages.get(index).lines();
    }

    public int maxPageLineCount() {
        if (pages == null) {
            return lineCount();
        }
        int max = 0;
        for (HologramPage page : pages) {
            max = Math.max(max, page.lineCount());
        }
        return max;
    }

    HologramBuilder toBuilder() {
        return new HologramBuilder(this);
    }

    public Hologram movedTo(Position newLocation) {
        return toBuilder()
                .location(Objects.requireNonNull(newLocation, "newLocation"))
                .build();
    }

    public Hologram linkedTo(String npcName) {
        return toBuilder()
                .linkedNpcName(Objects.requireNonNull(npcName, "npcName"))
                .build();
    }

    public Hologram unlinked() {
        return toBuilder().linkedNpcName(null).build();
    }

    public Hologram withClickCommand(@Nullable String command) {
        return toBuilder().clickCommand(command).build();
    }

    public Hologram withLeaderboard(@Nullable LeaderboardSpec spec) {
        return toBuilder().leaderboard(spec).build();
    }

    public Hologram withGrowUp(boolean grow) {
        return toBuilder().growUp(grow).build();
    }

    public Hologram withScope(@Nullable ServerScope newScope) {
        return toBuilder().scope(newScope).build();
    }

    public Hologram withActionAdded(ClickAction action) {
        Objects.requireNonNull(action, "action");
        if (actions.size() >= MAX_ACTIONS) {
            throw new IllegalArgumentException("a hologram may not exceed " + MAX_ACTIONS + " actions");
        }
        List<ClickAction> updated = new java.util.ArrayList<>(actions);
        updated.add(action);
        return toBuilder().actions(updated).build();
    }

    public Hologram withActionRemovedAt(int index) {
        if (index < 0 || index >= actions.size()) {
            throw new IndexOutOfBoundsException("action index out of range: " + index);
        }
        List<ClickAction> updated = new java.util.ArrayList<>(actions);
        updated.remove(index);
        return toBuilder().actions(updated).build();
    }

    public Hologram withActionsCleared() {
        return toBuilder().actions(List.of()).build();
    }

    public Hologram withActionInsertedAt(int index, ClickAction action) {
        Objects.requireNonNull(action, "action");
        if (index < 0 || index > actions.size()) {
            throw new IndexOutOfBoundsException("action insert index out of range: " + index);
        }
        if (actions.size() >= MAX_ACTIONS) {
            throw new IllegalArgumentException("a hologram may not exceed " + MAX_ACTIONS + " actions");
        }
        List<ClickAction> updated = new java.util.ArrayList<>(actions);
        updated.add(index, action);
        return toBuilder().actions(updated).build();
    }

    public Hologram withActionSetAt(int index, ClickAction action) {
        Objects.requireNonNull(action, "action");
        if (index < 0 || index >= actions.size()) {
            throw new IndexOutOfBoundsException("action index out of range: " + index);
        }
        List<ClickAction> updated = new java.util.ArrayList<>(actions);
        updated.set(index, action);
        return toBuilder().actions(updated).build();
    }

    public Hologram withActionMoved(int from, int to) {
        if (from < 0 || from >= actions.size() || to < 0 || to >= actions.size()) {
            throw new IndexOutOfBoundsException("action move index out of range: " + from + " -> " + to);
        }
        List<ClickAction> updated = new java.util.ArrayList<>(actions);
        ClickAction moved = updated.remove(from);
        updated.add(to, moved);
        return toBuilder().actions(updated).build();
    }

    public boolean hasActions() {
        return !actions.isEmpty();
    }

    public Hologram withPages(@Nullable List<HologramPage> newPages) {
        if (newPages == null || newPages.size() <= 1) {
            HologramBuilder builder = toBuilder().pages(null);
            if (newPages != null && newPages.size() == 1) {
                builder.content(content.withLines(newPages.get(0).lines()));
            }
            return builder.build();
        }
        List<HologramPage> copy = List.copyOf(newPages);
        return toBuilder()
                .pages(copy)
                .content(content.withLines(copy.get(0).lines()))
                .build();
    }

    public Hologram withPageAppended(HologramPage page) {
        Objects.requireNonNull(page, "page");
        List<HologramPage> next = new java.util.ArrayList<>(currentPages());
        next.add(page);
        return withPages(next);
    }

    public Hologram withPageRemoved(int index) {
        if (pages == null) {
            throw new IllegalStateException("not a multi-page hologram");
        }
        if (index < 0 || index >= pages.size()) {
            throw new IndexOutOfBoundsException("page index out of range: " + index);
        }
        List<HologramPage> next = new java.util.ArrayList<>(pages);
        next.remove(index);
        return withPages(next);
    }

    private List<HologramPage> currentPages() {
        if (pages != null) {
            return pages;
        }
        return lines().isEmpty() ? List.of() : List.of(HologramPage.of(lines()));
    }

    public Hologram withLines(List<HologramLine> newLines) {
        return withContent(content.withLines(newLines));
    }

    public Hologram renamedTo(HologramName newName) {
        return toBuilder().name(Objects.requireNonNull(newName, "newName")).build();
    }

    public Hologram withLineAppended(HologramLine line) {
        return withContent(content.withLineAppended(line));
    }

    public Hologram withLineReplaced(int index, HologramLine line) {
        return withContent(content.withLineReplaced(index, line));
    }

    public Hologram withLineInserted(int index, HologramLine line) {
        return withContent(content.withLineInserted(index, line));
    }

    public Hologram withLineRemoved(int index) {
        return withContent(content.withLineRemoved(index));
    }

    public Hologram asItem(String newItemMaterial) {
        return withContent(content.asItem(newItemMaterial));
    }

    public Hologram asBlock(String newBlockData) {
        return withContent(content.asBlock(newBlockData));
    }

    public Hologram asHead(String newHeadTexture) {
        return withContent(content.asHead(newHeadTexture));
    }

    public Hologram asEntity(String newEntityType) {
        return withContent(content.asEntity(newEntityType));
    }

    public Hologram withAppearance(Appearance newAppearance) {
        return toBuilder()
                .appearance(Objects.requireNonNull(newAppearance, "newAppearance"))
                .build();
    }

    public Hologram withVisibility(Visibility newVisibility) {
        return toBuilder()
                .visibility(Objects.requireNonNull(newVisibility, "newVisibility"))
                .build();
    }

    public Hologram withRotation(Rotation newRotation) {
        return toBuilder()
                .rotation(Objects.requireNonNull(newRotation, "newRotation"))
                .build();
    }

    public Hologram withRefreshIntervalTicks(int ticks) {
        if (ticks < 0) {
            throw new IllegalArgumentException("refreshIntervalTicks must not be negative: " + ticks);
        }
        return toBuilder().refreshIntervalTicks(ticks).build();
    }

    private Hologram withContent(HologramContent newContent) {
        HologramBuilder builder = toBuilder().content(newContent);
        if (pages != null && !newContent.lines().isEmpty()) {
            List<HologramPage> synced = new java.util.ArrayList<>(pages);
            synced.set(0, HologramPage.of(newContent.lines()));
            builder.pages(synced);
        }
        return builder.build();
    }
}
