package com.uxplima.uxmessentials.npc.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.npc.adapter.outbound.EquipmentPayloads;
import com.uxplima.uxmessentials.npc.domain.EquipmentSlot;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.menu.property.ChildClickHandler;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.PropertyClick;
import com.uxplima.uxmlib.menu.property.SelectorButton;
import com.uxplima.uxmlib.scheduler.Scheduler;

final class NpcEquipmentProperty implements EditableProperty {

    private final GuiText guiText;
    private final Messages messages;
    private final NpcEditorSubLayouts.EquipmentLayout layout;
    private final Supplier<Map<EquipmentSlot, String>> current;
    private final BiConsumer<EquipmentSlot, String> setSlot;
    private final Function<EquipmentSlot, Void> clearSlot;
    private final Scheduler scheduler;

    private static final List<EquipmentSlot> SLOT_ORDER = List.of(
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND,
            EquipmentSlot.OFFHAND);

    NpcEquipmentProperty(
            GuiText guiText,
            Messages messages,
            NpcEditorSubLayouts.EquipmentLayout layout,
            Supplier<Map<EquipmentSlot, String>> current,
            BiConsumer<EquipmentSlot, String> setSlot,
            Function<EquipmentSlot, Void> clearSlot,
            Scheduler scheduler) {
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.layout = Objects.requireNonNull(layout, "layout");
        this.current = Objects.requireNonNull(current, "current");
        this.setSlot = Objects.requireNonNull(setSlot, "setSlot");
        this.clearSlot = Objects.requireNonNull(clearSlot, "clearSlot");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public String label() {
        return NpcMessageKey.NPC_GUI_PROP_EQUIPMENT.key();
    }

    @Override
    public Material icon() {
        return Material.ARMOR_STAND;
    }

    @Override
    public String valueLore(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        int worn = current.get().size();
        return worn == 0 ? "" : Integer.toString(worn);
    }

    @Override
    public void onClick(PropertyClick context) {
        Objects.requireNonNull(context, "context");
        openGrid(context);
    }

    private void openGrid(PropertyClick context) {
        Map<EquipmentSlot, String> worn = current.get();
        List<Integer> slots = layout.allSlots();
        List<SelectorButton> buttons = new ArrayList<>();
        for (int i = 0; i < SLOT_ORDER.size() && i < slots.size(); i++) {
            EquipmentSlot slot = SLOT_ORDER.get(i);
            buttons.add(slotButton(context, slots.get(i), slot, worn.get(slot)));
        }
        buttons.add(SelectorButton.of(
                layout.backSlot(), backIcon(context), () -> context.reopen().run()));
        context.opener()
                .openSelector(
                        context.viewer(),
                        guiText.text(BukkitRefs.toRef(context.viewer()), NpcMessageKey.NPC_GUI_EQUIP_TITLE),
                        layout.rows(),
                        layout.fillerIcon(),
                        buttons);
    }

    private SelectorButton slotButton(
            PropertyClick context, int gridSlot, EquipmentSlot slot, @org.jspecify.annotations.Nullable String token) {
        ItemStack icon = slotIcon(context, slot, token, gridSlot);
        ChildClickHandler handler = (rightClick, shiftClick) -> {
            if (shiftClick && !rightClick) {
                clear(context, slot);
            } else if (!rightClick) {
                setFromHand(context, slot);
            }
        };
        return new SelectorButton(gridSlot, icon, handler);
    }

    private ItemStack slotIcon(
            PropertyClick context, EquipmentSlot slot, @org.jspecify.annotations.Nullable String token, int position) {
        Material material = iconFor(token);
        return ItemBuilder.of(material)
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        guiText.text(
                                BukkitRefs.toRef(context.viewer()),
                                NpcMessageKey.NPC_GUI_EQUIP_SLOT_NAME,
                                Map.of("slot", label(slot))),
                        guiText.text(
                                BukkitRefs.toRef(context.viewer()),
                                NpcMessageKey.NPC_GUI_EQUIP_SLOT_HINTS,
                                Map.of("item", describe(BukkitRefs.toRef(context.viewer()), token))),
                        position))
                .build();
    }

    private ItemStack backIcon(PropertyClick context) {
        return ItemBuilder.of(layout.backIcon())
                .name(guiText.text(BukkitRefs.toRef(context.viewer()), NpcMessageKey.NPC_GUI_EQUIP_BACK))
                .build();
    }

    private void setFromHand(PropertyClick context, EquipmentSlot slot) {
        ItemStack hand = context.viewer().getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            scheduler.entity(context.viewer(), () -> openGrid(context));
            return;
        }
        String token = EquipmentPayloads.serialize(hand);
        scheduler.async(() -> {
            setSlot.accept(slot, token);
            scheduler.entity(context.viewer(), () -> openGrid(context));
        });
    }

    private void clear(PropertyClick context, EquipmentSlot slot) {
        scheduler.async(() -> {
            clearSlot.apply(slot);
            scheduler.entity(context.viewer(), () -> openGrid(context));
        });
    }

    private Material iconFor(@org.jspecify.annotations.Nullable String token) {
        return EquipmentPayloads.resolve(token).map(ItemStack::getType).orElse(layout.emptyIcon());
    }

    private String describe(PlayerRef viewer, @org.jspecify.annotations.Nullable String token) {
        return EquipmentPayloads.resolve(token)
                .map(item -> item.getType().name())
                .orElseGet(() -> messages.fragment(viewer, NpcMessageKey.NPC_GUI_EQUIP_EMPTY, Map.of()));
    }

    private static String label(EquipmentSlot slot) {
        return slot.name();
    }
}
