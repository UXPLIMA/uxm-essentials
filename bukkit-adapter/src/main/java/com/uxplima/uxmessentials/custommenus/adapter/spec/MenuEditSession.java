package com.uxplima.uxmessentials.custommenus.adapter.spec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.custommenus.adapter.inbound.command.OpenCommandSpec;
import com.uxplima.uxmlib.menu.spec.BedrockFormSpec;
import com.uxplima.uxmlib.menu.spec.ClickKind;
import com.uxplima.uxmlib.menu.spec.ItemType;
import com.uxplima.uxmlib.menu.spec.LoreMode;
import com.uxplima.uxmlib.menu.spec.MenuItemSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.Ref;
import com.uxplima.uxmlib.menu.spec.RefreshSpec;
import com.uxplima.uxmlib.menu.spec.Requirement;
import com.uxplima.uxmlib.menu.spec.RequirementSpec;
import com.uxplima.uxmlib.menu.spec.RichMeta;
import com.uxplima.uxmlib.menu.spec.SlotSet;
import org.jspecify.annotations.Nullable;

public final class MenuEditSession {

    private static final int BOTTOM_SLOTS = 36;

    private static final int BOTTOM_ROWS = 6;

    private String title;
    private int rows;
    private RefreshSpec refresh;
    private List<Ref> openRequirement;
    private List<Ref> openActions;
    private List<Ref> closeActions;
    private final LinkedHashMap<String, MenuItemSpec> items;
    private @Nullable String inventoryType;
    private Map<String, String> placeholders;
    private long clickCooldownMs;
    private boolean bottomInventory;
    private boolean chestOnly;
    private @Nullable BedrockFormSpec bedrock;
    private @Nullable OpenCommandSpec command;

    private MenuEditSession(MenuSpec spec, @Nullable OpenCommandSpec command) {
        Objects.requireNonNull(spec, "spec");
        this.title = spec.title();
        this.rows = spec.rows();
        this.refresh = spec.refresh();
        this.openRequirement = List.copyOf(spec.openRequirement());
        this.openActions = List.copyOf(spec.openActions());
        this.closeActions = List.copyOf(spec.closeActions());
        this.items = new LinkedHashMap<>(spec.items());
        this.inventoryType = spec.inventoryType().orElse(null);
        this.placeholders = new LinkedHashMap<>(spec.placeholders());
        this.clickCooldownMs = spec.clickCooldownMs();
        this.bottomInventory = spec.bottomInventory();
        this.chestOnly = spec.chestOnly();
        this.bedrock = spec.bedrock().orElse(null);
        this.command = command;
    }

    public static MenuEditSession from(MenuSpec spec) {
        return new MenuEditSession(spec, null);
    }

    public static MenuEditSession from(MenuSpec spec, @Nullable OpenCommandSpec command) {
        return new MenuEditSession(spec, command);
    }

    public MenuEditSession addItem(String id, MenuItemSpec item) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(item, "item");
        items.put(id, item);
        return this;
    }

    public MenuEditSession removeItem(String id) {
        Objects.requireNonNull(id, "id");
        items.remove(id);
        return this;
    }

    public MenuEditSession moveItem(String id, SlotSet slots) {
        Objects.requireNonNull(slots, "slots");
        return updateItem(id, item -> item.withSlots(slots));
    }

    public MenuEditSession updateItem(String id, UnaryOperator<MenuItemSpec> mutation) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(mutation, "mutation");
        MenuItemSpec current = items.get(id);
        if (current != null) {
            items.put(id, Objects.requireNonNull(mutation.apply(current), "mutation result"));
        }
        return this;
    }

    public Optional<MenuItemSpec> item(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(items.get(id));
    }

    public MenuEditSession setMaterial(String id, String material) {
        Objects.requireNonNull(material, "material");
        return updateItem(id, item -> item.withMaterial(material));
    }

    public MenuEditSession setName(String id, String name) {
        Objects.requireNonNull(name, "name");
        return updateItem(id, item -> item.withName(name));
    }

    public MenuEditSession setLore(String id, List<String> lore) {
        Objects.requireNonNull(lore, "lore");
        return updateItem(id, item -> item.withLore(lore));
    }

    public MenuEditSession setSlots(String id, SlotSet slots) {
        Objects.requireNonNull(slots, "slots");
        return updateItem(id, item -> item.withSlots(slots));
    }

    public MenuEditSession setPriority(String id, int priority) {
        return updateItem(id, item -> item.withPriority(priority));
    }

    public MenuEditSession setType(String id, ItemType type) {
        Objects.requireNonNull(type, "type");
        return updateItem(
                id, item -> item.withType(type).withToPage(type == ItemType.JUMP ? Math.max(1, item.toPage()) : 0));
    }

    public MenuEditSession setToPage(String id, int page) {
        return updateItem(id, item -> item.type() == ItemType.JUMP ? item.withToPage(Math.max(1, page)) : item);
    }

    public MenuEditSession setLoreMode(String id, LoreMode loreMode) {
        Objects.requireNonNull(loreMode, "loreMode");
        return updateItem(id, item -> item.withLoreMode(loreMode));
    }

    public MenuEditSession setAmount(String id, int amount) {
        return updateItem(id, item -> item.withDecor(item.decor().withAmount(amount)));
    }

    public MenuEditSession setModelData(String id, Optional<Integer> modelData) {
        Objects.requireNonNull(modelData, "modelData");
        return updateItem(id, item -> item.withDecor(item.decor().withModelData(modelData)));
    }

    public MenuEditSession setGlow(String id, boolean glow) {
        return updateItem(id, item -> item.withDecor(item.decor().withGlow(glow)));
    }

    public MenuEditSession setVanillaTooltipHidden(String id, boolean hidden) {
        return updateItem(id, item -> {
            RichMeta meta = item.decor().meta();
            return item.withDecor(item.decor()
                    .withMeta(meta.withComponents(
                            meta.components().withHideVanillaTooltip(hidden ? Optional.empty() : Optional.of(false)))));
        });
    }

    public MenuEditSession setFlags(String id, List<String> flags) {
        Objects.requireNonNull(flags, "flags");
        return updateItem(id, item -> item.withDecor(item.decor().withFlagTokens(flags)));
    }

    public List<Ref> clickActions(String id, ClickKind kind) {
        Objects.requireNonNull(kind, "kind");
        return item(id).map(item -> item.click().actions().getOrDefault(kind, List.of()))
                .orElseGet(List::of);
    }

    public MenuEditSession setClickActions(String id, ClickKind kind, List<Ref> refs) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(refs, "refs");
        return updateItem(id, item -> item.withClick(item.click().withGestureActions(kind, refs)));
    }

    public MenuEditSession addAction(String id, ClickKind kind, Ref ref) {
        Objects.requireNonNull(ref, "ref");
        List<Ref> next = new ArrayList<>(clickActions(id, kind));
        next.add(ref);
        return setClickActions(id, kind, next);
    }

    public MenuEditSession removeAction(String id, ClickKind kind, int index) {
        List<Ref> next = new ArrayList<>(clickActions(id, kind));
        if (index >= 0 && index < next.size()) {
            next.remove(index);
        }
        return setClickActions(id, kind, next);
    }

    public MenuEditSession moveAction(String id, ClickKind kind, int index, int direction) {
        List<Ref> next = new ArrayList<>(clickActions(id, kind));
        int target = index + direction;
        if (index >= 0 && index < next.size() && target >= 0 && target < next.size()) {
            next.add(target, next.remove(index));
        }
        return setClickActions(id, kind, next);
    }

    public MenuEditSession setClickRequirement(String id, ClickKind kind, RequirementSpec requirement) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(requirement, "requirement");
        return updateItem(id, item -> item.withClick(item.click().withGestureRequirement(kind, requirement)));
    }

    public List<Ref> viewConditions(String id) {
        return item(id).map(item -> item.view().requirements().stream()
                        .map(Requirement::condition)
                        .toList())
                .orElseGet(List::of);
    }

    public MenuEditSession setViewConditions(String id, List<Ref> conditions) {
        Objects.requireNonNull(conditions, "conditions");
        List<Requirement> requirements =
                conditions.stream().map(ref -> new Requirement(ref, false)).toList();
        return updateItem(id, item -> item.withView(item.view().withRequirements(requirements)));
    }

    public MenuEditSession addRequirement(String id, Ref requirement) {
        Objects.requireNonNull(requirement, "requirement");
        List<Ref> next = new ArrayList<>(viewConditions(id));
        next.add(requirement);
        return setViewConditions(id, next);
    }

    public MenuEditSession removeRequirement(String id, int index) {
        List<Ref> next = new ArrayList<>(viewConditions(id));
        if (index >= 0 && index < next.size()) {
            next.remove(index);
        }
        return setViewConditions(id, next);
    }

    public MenuEditSession moveRequirement(String id, int index, int direction) {
        List<Ref> next = new ArrayList<>(viewConditions(id));
        int target = index + direction;
        if (index >= 0 && index < next.size() && target >= 0 && target < next.size()) {
            next.add(target, next.remove(index));
        }
        return setViewConditions(id, next);
    }

    public MenuEditSession setViewMinimum(String id, int minimum) {
        return updateItem(id, item -> item.withView(item.view().withMinimum(minimum)));
    }

    public MenuEditSession setViewDeny(String id, List<Ref> deny) {
        Objects.requireNonNull(deny, "deny");
        return updateItem(id, item -> item.withView(item.view().withDeny(deny)));
    }

    public Map<String, MenuItemSpec> items() {
        return Map.copyOf(items);
    }

    public MenuEditSession setTitle(String title) {
        this.title = Objects.requireNonNull(title, "title");
        return this;
    }

    public MenuEditSession setRows(int rows) {
        this.rows = rows;
        dropOrphanedItems();
        return this;
    }

    public MenuEditSession setInventoryType(@Nullable String inventoryType) {
        this.inventoryType = inventoryType;
        return this;
    }

    public MenuEditSession setRefresh(RefreshSpec refresh) {
        this.refresh = Objects.requireNonNull(refresh, "refresh");
        return this;
    }

    public MenuEditSession setRefresh(boolean enabled, int intervalTicks) {
        this.refresh = enabled
                ? new RefreshSpec(true, Math.max(1, intervalTicks))
                : new RefreshSpec(false, Math.max(0, intervalTicks));
        return this;
    }

    public MenuEditSession setPlaceholders(Map<String, String> placeholders) {
        this.placeholders = new LinkedHashMap<>(Objects.requireNonNull(placeholders, "placeholders"));
        return this;
    }

    public MenuEditSession setClickCooldownMs(long clickCooldownMs) {
        this.clickCooldownMs = clickCooldownMs;
        return this;
    }

    public MenuEditSession setBottomInventory(boolean bottomInventory) {
        this.bottomInventory = bottomInventory;
        if (bottomInventory) {
            this.rows = BOTTOM_ROWS;
            this.inventoryType = null;
        }
        dropOrphanedItems();
        return this;
    }

    public MenuEditSession setChestOnly(boolean chestOnly) {
        this.chestOnly = chestOnly;
        return this;
    }

    public MenuEditSession setBedrock(@Nullable BedrockFormSpec bedrock) {
        this.bedrock = bedrock;
        return this;
    }

    public MenuEditSession setOpenRequirement(List<Ref> openRequirement) {
        this.openRequirement = List.copyOf(Objects.requireNonNull(openRequirement, "openRequirement"));
        return this;
    }

    public MenuEditSession setOpenActions(List<Ref> openActions) {
        this.openActions = List.copyOf(Objects.requireNonNull(openActions, "openActions"));
        return this;
    }

    public MenuEditSession setCloseActions(List<Ref> closeActions) {
        this.closeActions = List.copyOf(Objects.requireNonNull(closeActions, "closeActions"));
        return this;
    }

    public MenuEditSession setCommand(@Nullable OpenCommandSpec command) {
        this.command = command;
        return this;
    }

    public String title() {
        return title;
    }

    public int rows() {
        return rows;
    }

    public Optional<String> inventoryType() {
        return Optional.ofNullable(inventoryType);
    }

    public long clickCooldownMs() {
        return clickCooldownMs;
    }

    public boolean bottomInventory() {
        return bottomInventory;
    }

    public boolean chestOnly() {
        return chestOnly;
    }

    public RefreshSpec refresh() {
        return refresh;
    }

    public List<Ref> openRequirement() {
        return openRequirement;
    }

    public List<Ref> openActions() {
        return openActions;
    }

    public List<Ref> closeActions() {
        return closeActions;
    }

    public Optional<OpenCommandSpec> command() {
        return Optional.ofNullable(command);
    }

    private void dropOrphanedItems() {
        int capacity = rows * 9 + (bottomInventory ? BOTTOM_SLOTS : 0);
        items.values().removeIf(item -> item.slots().slots().stream().anyMatch(slot -> slot >= capacity));
    }

    public MenuSpec toSpec() {
        return new MenuSpec(
                title,
                rows,
                refresh,
                openRequirement,
                openActions,
                closeActions,
                Map.copyOf(items),
                Optional.ofNullable(inventoryType),
                Map.copyOf(placeholders),
                clickCooldownMs,
                bottomInventory,
                chestOnly,
                Optional.ofNullable(bedrock),
                Map.of());
    }
}
