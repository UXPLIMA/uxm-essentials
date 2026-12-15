package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.GuiMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.SelectorButton;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DurationPickerView {

    private static final int ROWS = 3;
    private static final String INPUT_KEY = "picker.duration";
    private static final int CUSTOM_SLOT = 18;
    private static final int BACK_SLOT = 22;
    private static final Material FILLER = Material.GRAY_STAINED_GLASS_PANE;
    private static final Material PRESET_ICON = Material.CLOCK;
    private static final Material CUSTOM_ICON = Material.WRITABLE_BOOK;
    private static final Material BACK_ICON = Material.FEATHER;

    private static final List<String> DEFAULT_PRESETS =
            List.of("30m", "1h", "6h", "12h", "1d", "3d", "7d", "14d", "30d");

    private final Menus menus;
    private final GuiText guiText;
    private final TextInput textInput;
    private final Messages messages;
    private final MessageSink sink;

    public DurationPickerView(
            Menus menus,
            GuiText guiText,
            Scheduler scheduler,
            TextInput textInput,
            Messages messages,
            MessageSink sink) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        Objects.requireNonNull(scheduler, "scheduler");
    }

    public static List<String> defaultPresets() {
        return DEFAULT_PRESETS;
    }

    public void open(Player viewer, PlayerRef viewerRef, Request request) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(viewerRef, "viewerRef");
        Objects.requireNonNull(request, "request");
        menus.openSelector(
                viewer, guiText.text(viewerRef, request.title()), ROWS, FILLER, buttons(viewer, viewerRef, request));
    }

    private List<SelectorButton> buttons(Player viewer, PlayerRef viewerRef, Request request) {
        List<SelectorButton> buttons = new ArrayList<>();
        List<String> presets = request.presets();
        for (int i = 0; i < presets.size() && presetSlot(i) < CUSTOM_SLOT; i++) {
            String preset = presets.get(i);
            buttons.add(SelectorButton.of(
                    presetSlot(i),
                    presetIcon(viewerRef, preset, presetSlot(i)),
                    () -> request.onPick().accept(preset)));
        }
        buttons.add(SelectorButton.of(
                CUSTOM_SLOT, customIcon(viewerRef, CUSTOM_SLOT), () -> promptCustom(viewer, viewerRef, request)));
        request.onBack().ifPresent(back -> buttons.add(SelectorButton.of(BACK_SLOT, backIcon(viewerRef), back)));
        return buttons;
    }

    private void promptCustom(Player viewer, PlayerRef viewerRef, Request request) {
        textInput.prompt(
                viewer,
                InputRequest.of(INPUT_KEY, GuiMessageKey.DURATION_PICKER_CUSTOM_PROMPT.key()),
                text -> resolveTyped(viewer, viewerRef, request, text),
                () -> open(viewer, viewerRef, request));
    }

    void resolveTyped(Player viewer, PlayerRef viewerRef, Request request, String input) {
        String trimmed = input.strip();
        if (!request.validator().apply(trimmed)) {
            sink.deliver(viewerRef, messages.resolve(viewerRef, request.rejectKey(), Map.of("input", trimmed)));
            promptCustom(viewer, viewerRef, request);
            return;
        }
        request.onPick().accept(trimmed);
    }

    private ItemStack presetIcon(PlayerRef viewer, String preset, int position) {
        return ItemBuilder.of(PRESET_ICON)
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        guiText.text(viewer, GuiMessageKey.DURATION_PICKER_PRESET_NAME, Map.of("duration", preset)),
                        List.of(guiText.text(viewer, GuiMessageKey.DURATION_PICKER_PRESET_LORE)),
                        position))
                .build();
    }

    private ItemStack customIcon(PlayerRef viewer, int position) {
        return ItemBuilder.of(CUSTOM_ICON)
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        guiText.text(viewer, GuiMessageKey.DURATION_PICKER_CUSTOM),
                        List.of(guiText.text(viewer, GuiMessageKey.DURATION_PICKER_CUSTOM_LORE)),
                        position))
                .build();
    }

    private ItemStack backIcon(PlayerRef viewer) {
        return ItemBuilder.of(BACK_ICON)
                .name(guiText.text(viewer, GuiMessageKey.DURATION_PICKER_BACK))
                .build();
    }

    private static int presetSlot(int index) {
        return index + (index / 7) * 2 + 1;
    }

    public record Request(
            MessageKey title,
            List<String> presets,
            Consumer<String> onPick,
            Function<String, Boolean> validator,
            MessageKey rejectKey,
            java.util.Optional<Runnable> onBack) {

        public Request {
            Objects.requireNonNull(title, "title");
            presets = List.copyOf(Objects.requireNonNull(presets, "presets"));
            Objects.requireNonNull(onPick, "onPick");
            Objects.requireNonNull(validator, "validator");
            Objects.requireNonNull(rejectKey, "rejectKey");
            Objects.requireNonNull(onBack, "onBack");
        }
    }
}
