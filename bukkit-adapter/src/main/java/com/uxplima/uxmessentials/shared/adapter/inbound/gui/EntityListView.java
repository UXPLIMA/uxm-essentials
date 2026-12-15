package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.GuiMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.Tooltips;
import com.uxplima.uxmlib.menu.EntityListSpec;
import com.uxplima.uxmlib.menu.Menus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class EntityListView<T> {

    private final Menus menus;
    private final GuiText guiText;
    private final EntityListLayout layout;
    private final MessageKey title;
    private final @Nullable MessageKey emptyTitle;
    private final @Nullable MessageKey emptyName;
    private final @Nullable MessageKey emptyLore;
    private final MessageKey prevName;
    private final MessageKey nextName;
    private final @Nullable MessageKey createName;
    private final @Nullable MessageKey createLore;
    private final Supplier<List<T>> entities;
    private final IconRenderer<T> iconRenderer;
    private final BiConsumer<Player, T> onSelect;
    private final @Nullable Consumer<Player> onCreate;
    private final @Nullable MessageKey actionName;
    private final @Nullable MessageKey actionLore;
    private final @Nullable Consumer<Player> onAction;
    private final @Nullable HubTrail trail;
    private final @Nullable String hubEntry;

    private EntityListView(Builder<T> builder) {
        this.menus = Objects.requireNonNull(builder.menus, "menus");
        this.guiText = Objects.requireNonNull(builder.guiText, "guiText");
        this.layout = Objects.requireNonNull(builder.layout, "layout");
        this.title = Objects.requireNonNull(builder.title, "title");
        this.emptyTitle = builder.emptyTitle;
        this.emptyName = builder.emptyName;
        this.emptyLore = builder.emptyLore;
        this.prevName = Objects.requireNonNull(builder.prevName, "prevName");
        this.nextName = Objects.requireNonNull(builder.nextName, "nextName");
        this.createName = builder.createName;
        this.createLore = builder.createLore;
        this.entities = Objects.requireNonNull(builder.entities, "entities");
        this.iconRenderer = Objects.requireNonNull(builder.iconRenderer, "iconRenderer");
        this.onSelect = Objects.requireNonNull(builder.onSelect, "onSelect");
        this.onCreate = builder.onCreate;
        this.actionName = builder.actionName;
        this.actionLore = builder.actionLore;
        this.onAction = builder.onAction;
        this.trail = builder.trail;
        this.hubEntry = builder.hubEntry;
    }

    public static <T> Builder<T> builder() {
        return new Builder<>();
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        menus.openList(player, spec(viewer));
    }

    private EntityListSpec spec(PlayerRef viewer) {
        List<T> snapshot = entities.get();
        AtomicReference<List<T>> shown = new AtomicReference<>(snapshot);
        MessageKey resolvedTitle = snapshot.isEmpty() && emptyTitle != null ? emptyTitle : title;
        EntityListSpec.Builder spec = EntityListSpec.builder()
                .title(guiText.text(viewer, resolvedTitle))
                .rows(layout.rows())
                .contentSlots(contentSlots())
                .navigation(
                        layout.base().prevSlot(),
                        layout.base().nextSlot(),
                        layout.base().navIcon())
                .navNames(guiText.text(viewer, prevName), guiText.text(viewer, nextName))
                .filler(layout.filler())
                .entities(() -> {
                    List<T> now = entities.get();
                    shown.set(now);
                    return List.<Object>copyOf(now);
                })
                .iconRenderer((v, entity) -> {
                    T typed = cast(entity);
                    ItemStack icon = iconRenderer.render(
                            BukkitRefs.toRef(v),
                            typed,
                            Objects.requireNonNull(shown.get(), "shown").indexOf(typed));
                    Tooltips.hide(icon, Tooltips.vanillaComponents());
                    return icon;
                })
                .onSelect((player, entity) -> onSelect.accept(player, cast(entity)));
        List<EntityListSpec.ExtraButton> extras = new ArrayList<>();
        if (snapshot.isEmpty() && emptyName != null) {
            extras.add(new EntityListSpec.ExtraButton(emptySlot(), emptyTile(viewer, emptySlot()), player -> {}));
        }
        if (onCreate != null && createName != null && layout.createSlot().isPresent()) {
            int slot = layout.createSlot().getAsInt();
            if (createLore == null) {
                spec.onCreate(slot, layout.createIcon(), guiText.text(viewer, createName), onCreate);
            } else {
                extras.add(new EntityListSpec.ExtraButton(
                        slot, button(viewer, layout.createIcon(), createName, createLore, slot), onCreate));
            }
        }
        if (onAction != null && actionName != null && layout.actionSlot().isPresent()) {
            int slot = layout.actionSlot().getAsInt();
            if (actionLore == null) {
                spec.onAction(slot, layout.actionIcon(), guiText.text(viewer, actionName), onAction);
            } else {
                extras.add(new EntityListSpec.ExtraButton(
                        slot, button(viewer, layout.actionIcon(), actionName, actionLore, slot), onAction));
            }
        }
        HubTrail hub = trail;
        if (hub != null && hubEntry != null && hub.cameFrom(viewer.uuid(), hubEntry)) {
            extras.add(new EntityListSpec.ExtraButton(
                    layout.rows() * 9 - 5,
                    ItemBuilder.of(Material.FEATHER)
                            .name(guiText.text(viewer, GuiMessageKey.HUB_BACK))
                            .build(),
                    hub::back));
        }
        if (!extras.isEmpty()) {
            spec.extraButtons(extras);
        }
        return spec.build();
    }

    private int emptySlot() {
        List<Integer> slots = contentSlots();
        return slots.get(slots.size() / 2);
    }

    private ItemStack button(PlayerRef viewer, Material icon, MessageKey name, MessageKey lore, int position) {
        return ItemBuilder.of(icon)
                .vanillaTooltip(false)
                .name(Tiles.blankName())
                .lore(Tiles.titled(guiText.text(viewer, name), guiText.text(viewer, lore), position))
                .build();
    }

    private ItemStack emptyTile(PlayerRef viewer, int position) {
        Component name = guiText.text(viewer, Objects.requireNonNull(emptyName));
        ItemBuilder item = ItemBuilder.of(Material.BARRIER);
        if (emptyLore == null) {
            return item.name(name).build();
        }
        return item.name(Tiles.blankName())
                .lore(Tiles.titled(name, guiText.text(viewer, emptyLore), position))
                .build();
    }

    @SuppressWarnings("unchecked")
    private T cast(Object entity) {
        return (T) entity;
    }

    private List<Integer> contentSlots() {
        return layout.explicitContentSlots().orElseGet(() -> {
            List<Integer> defaults = new ArrayList<>();
            int limit = (layout.rows() - 1) * 9;
            for (int slot = 0; slot < limit; slot++) {
                defaults.add(slot);
            }
            return defaults;
        });
    }

    @FunctionalInterface
    public interface IconRenderer<T> {
        ItemStack render(PlayerRef viewer, T entity, int position);
    }

    @NullMarked
    public static final class Builder<T> {
        private @Nullable Menus menus;
        private @Nullable GuiText guiText;
        private @Nullable EntityListLayout layout;
        private @Nullable MessageKey title;
        private @Nullable MessageKey emptyTitle;
        private @Nullable MessageKey emptyName;
        private @Nullable MessageKey emptyLore;
        private @Nullable MessageKey prevName;
        private @Nullable MessageKey nextName;
        private @Nullable MessageKey createName;
        private @Nullable MessageKey createLore;
        private @Nullable Supplier<List<T>> entities;
        private @Nullable IconRenderer<T> iconRenderer;
        private @Nullable BiConsumer<Player, T> onSelect;
        private @Nullable Consumer<Player> onCreate;
        private @Nullable MessageKey actionName;
        private @Nullable MessageKey actionLore;
        private @Nullable Consumer<Player> onAction;
        private @Nullable HubTrail trail;
        private @Nullable String hubEntry;

        private Builder() {}

        public Builder<T> menus(Menus menus) {
            this.menus = Objects.requireNonNull(menus, "menus");
            return this;
        }

        public Builder<T> guiText(GuiText guiText) {
            this.guiText = Objects.requireNonNull(guiText, "guiText");
            return this;
        }

        public Builder<T> layout(EntityListLayout layout) {
            this.layout = Objects.requireNonNull(layout, "layout");
            return this;
        }

        public Builder<T> title(MessageKey title) {
            this.title = Objects.requireNonNull(title, "title");
            return this;
        }

        public Builder<T> emptyTile(MessageKey emptyName, MessageKey emptyLore) {
            this.emptyName = Objects.requireNonNull(emptyName, "emptyName");
            this.emptyLore = Objects.requireNonNull(emptyLore, "emptyLore");
            return this;
        }

        public Builder<T> emptyTitle(MessageKey emptyTitle) {
            this.emptyTitle = Objects.requireNonNull(emptyTitle, "emptyTitle");
            return this;
        }

        public Builder<T> navNames(MessageKey prevName, MessageKey nextName) {
            this.prevName = Objects.requireNonNull(prevName, "prevName");
            this.nextName = Objects.requireNonNull(nextName, "nextName");
            return this;
        }

        public Builder<T> entities(Supplier<List<T>> entities) {
            this.entities = Objects.requireNonNull(entities, "entities");
            return this;
        }

        public Builder<T> iconRenderer(IconRenderer<T> iconRenderer) {
            this.iconRenderer = Objects.requireNonNull(iconRenderer, "iconRenderer");
            return this;
        }

        public Builder<T> onSelect(BiConsumer<Player, T> onSelect) {
            this.onSelect = Objects.requireNonNull(onSelect, "onSelect");
            return this;
        }

        public Builder<T> onCreate(MessageKey createName, Consumer<Player> onCreate) {
            this.createName = Objects.requireNonNull(createName, "createName");
            this.onCreate = Objects.requireNonNull(onCreate, "onCreate");
            return this;
        }

        public Builder<T> onCreate(MessageKey createName, MessageKey createLore, Consumer<Player> onCreate) {
            this.createLore = Objects.requireNonNull(createLore, "createLore");
            return onCreate(createName, onCreate);
        }

        public Builder<T> onAction(MessageKey name, MessageKey lore, Consumer<Player> onAction) {
            this.actionLore = Objects.requireNonNull(lore, "lore");
            return onAction(name, onAction);
        }

        public Builder<T> onAction(MessageKey name, Consumer<Player> onAction) {
            this.actionName = Objects.requireNonNull(name, "name");
            this.onAction = Objects.requireNonNull(onAction, "onAction");
            return this;
        }

        public Builder<T> hubEntry(HubTrail trail, String entryId) {
            this.trail = Objects.requireNonNull(trail, "trail");
            this.hubEntry = Objects.requireNonNull(entryId, "entryId");
            return this;
        }

        public EntityListView<T> build() {
            return new EntityListView<>(this);
        }
    }
}
