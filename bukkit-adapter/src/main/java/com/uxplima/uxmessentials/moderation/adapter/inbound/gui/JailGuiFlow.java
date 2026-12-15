package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.DurationPickerView;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListView;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.PlayerPickerView;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.menu.Menus;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JailGuiFlow {

    static final String PERMANENT_TOKEN = "permanent";

    private static final Material JAIL_ICON = Material.IRON_BARS;

    private final Menus menus;
    private final GuiText guiText;
    private final Scheduler scheduler;
    private final ModerationServices services;
    private final PlayerPickerView picker;
    private final DurationPickerView durations;
    private final EntityListLayout chooserLayout;
    private final Messages messages;
    private final MessageSink sink;

    public JailGuiFlow(
            Menus menus,
            GuiText guiText,
            Scheduler scheduler,
            ModerationServices services,
            PlayerPickerView picker,
            DurationPickerView durations,
            Messages messages,
            MessageSink sink) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.services = Objects.requireNonNull(services, "services");
        this.picker = Objects.requireNonNull(picker, "picker");
        this.durations = Objects.requireNonNull(durations, "durations");
        this.chooserLayout = EntityListLayout.paginatedDefault(JAIL_ICON);
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    public void open(Player viewer, PlayerRef viewerRef, Footers footers) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(viewerRef, "viewerRef");
        Objects.requireNonNull(footers, "footers");
        picker.open(viewer, viewerRef, pickRequest(viewer, viewerRef, footers));
    }

    private PlayerPickerView.Request pickRequest(Player viewer, PlayerRef viewerRef, Footers footers) {
        return new PlayerPickerView.Request(
                ModerationMessageKey.MOD_GUI_JAIL_HUB_TITLE,
                target -> openChooser(viewer, viewerRef, target),
                name -> services.targets().resolveOrNeverJoined(name),
                ModerationMessageKey.UNKNOWN_TARGET,
                footers.buttons());
    }

    private void openChooser(Player viewer, PlayerRef viewerRef, PlayerRef target) {
        AtomicReference<List<String>> snapshot = new AtomicReference<>(List.of());
        EntityListView<String> chooser = EntityListView.<String>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(chooserLayout)
                .title(ModerationMessageKey.MOD_GUI_JAIL_CHOOSE_TITLE)
                .navNames(ModerationMessageKey.MOD_GUI_JAIL_CHOOSE_PREV, ModerationMessageKey.MOD_GUI_JAIL_CHOOSE_NEXT)
                .entities(snapshot::get)
                .iconRenderer(this::chooserIcon)
                .onSelect((player, jail) -> openDuration(player, BukkitRefs.toRef(player), target, jail))
                .build();
        scheduler.async(() -> {
            List<String> names = services.listJails().names();
            snapshot.set(names);
            scheduler.onEntity(viewerRef, () -> openChooserOrNotice(viewer, viewerRef, names, chooser));
        });
    }

    private void openChooserOrNotice(
            Player viewer, PlayerRef viewerRef, List<String> names, EntityListView<String> chooser) {
        if (names.isEmpty()) {
            sink.deliver(
                    viewerRef, messages.resolve(viewerRef, ModerationMessageKey.MOD_GUI_JAIL_CHOOSE_EMPTY, Map.of()));
            return;
        }
        chooser.open(viewer, viewerRef);
    }

    private ItemStack chooserIcon(PlayerRef viewer, String jail, int position) {
        Map<String, String> ph = Map.of("jail", jail);
        return ItemBuilder.of(JAIL_ICON)
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        guiText.text(viewer, ModerationMessageKey.MOD_GUI_JAIL_CHOOSE_ENTRY_NAME, ph),
                        guiText.text(viewer, ModerationMessageKey.MOD_GUI_JAIL_CHOOSE_ENTRY_LORE, ph),
                        position))
                .build();
    }

    private void openDuration(Player viewer, PlayerRef viewerRef, PlayerRef target, String jail) {
        durations.open(
                viewer,
                viewerRef,
                new DurationPickerView.Request(
                        ModerationMessageKey.MOD_GUI_JAIL_DURATION_TITLE,
                        permanentFirstPresets(),
                        duration -> {
                            viewer.closeInventory();
                            services.lane()
                                    .run(
                                            viewerRef,
                                            target,
                                            () -> services.jail()
                                                    .jail(viewerRef, target, jail, duration, Optional.empty()));
                        },
                        JailGuiFlow::isJailDuration,
                        ModerationMessageKey.MOD_GUI_JAIL_DURATION_REJECT,
                        Optional.of(() -> openChooser(viewer, viewerRef, target))));
    }

    private static List<String> permanentFirstPresets() {
        List<String> presets = new ArrayList<>();
        presets.add(PERMANENT_TOKEN);
        presets.addAll(DurationPickerView.defaultPresets());
        return List.copyOf(presets);
    }

    private static boolean isJailDuration(String raw) {
        return !SanctionDuration.parse(raw).malformed();
    }

    public record Footers(List<PlayerPickerView.FooterButton> buttons) {

        public Footers {
            buttons = List.copyOf(Objects.requireNonNull(buttons, "buttons"));
        }
    }
}
