package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpSoundSelectorView.SoundOption;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpSoundMenu {

    static final String SPEC_ID = "warp-sounds";

    private static final String SPEC_RESOURCE = "modules/warps/gui/warp-sounds.conf";

    private final Menus menus;
    private final WarpSoundSelectorView optionSource;
    private final WarpEditorView editorView;
    private final TextInput textInput;

    private WarpSoundMenu(
            Menus menus, WarpSoundSelectorView optionSource, WarpEditorView editorView, TextInput textInput) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.optionSource = Objects.requireNonNull(optionSource, "optionSource");
        this.editorView = Objects.requireNonNull(editorView, "editorView");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
    }

    public static WarpSoundMenu create(
            Menus menus, WarpSoundSelectorView optionSource, WarpEditorView editorView, TextInput textInput) {
        return new WarpSoundMenu(menus, optionSource, editorView, textInput);
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("warp:sound-options", ctx -> optionSource.getOptions());
        MenuText.markup(
                bindings,
                "sound",
                ctx -> optionSource.nameOf(ctx.entry(SoundOption.class), BukkitRefs.toRef(ctx.viewer())));
        MenuText.text(
                bindings,
                "sound_material",
                ctx -> ctx.entry(SoundOption.class).material().name());
        bindings.action("warp:set-sound", this::setSound);
        bindings.action("warp:custom-sound", this::customSound);
        bindings.action("warp:remove-sound", this::removeSound);
        bindings.action("warp:edit-back", this::back);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 3, EngineLog.of(log)));
    }

    public void open(Player viewer, WarpSoundEdit edit) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(edit, "edit");
        menus.open(viewer, SPEC_ID, edit);
    }

    private void setSound(MenuActionContext ctx) {
        SoundOption option = ctx.entry(SoundOption.class);
        saveThenReopen(ctx, Optional.of(option.soundName()));
    }

    private void customSound(MenuActionContext ctx) {
        WarpSoundEdit edit = ctx.subject(WarpSoundEdit.class);
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        WarpsMessageKey promptKey = edit.departure()
                ? WarpsMessageKey.WARP_EDITOR_SOUND_DEPARTURE_PROMPT
                : WarpsMessageKey.WARP_EDITOR_SOUND_ARRIVAL_PROMPT;
        player.closeInventory();
        textInput.prompt(
                player,
                InputRequest.of("warp.sound", promptKey.key()),
                input -> save(edit, Optional.of(input.toLowerCase(Locale.ROOT)), player, viewer),
                () -> open(ctx.viewer(), edit));
    }

    private void removeSound(MenuActionContext ctx) {
        saveThenReopen(ctx, Optional.empty());
    }

    private void back(MenuActionContext ctx) {
        reopenEditor(ctx);
    }

    private void saveThenReopen(MenuActionContext ctx, Optional<String> sound) {
        save(ctx.subject(WarpSoundEdit.class), sound, ctx.player(), BukkitRefs.toRef(ctx.viewer()));
    }

    private void save(WarpSoundEdit edit, Optional<String> sound, Player player, PlayerRef viewer) {
        String name = edit.warp().value();
        editorView.edit(
                name,
                null,
                player,
                viewer,
                warp -> {
                    if (edit.departure()) {
                        warp.setDepartureSound(sound);
                    } else {
                        warp.setArrivalSound(sound);
                    }
                },
                () -> editorView.open(player, viewer, name, null));
    }

    private void reopenEditor(MenuActionContext ctx) {
        editorView.open(
                ctx.player(),
                BukkitRefs.toRef(ctx.viewer()),
                ctx.subject(WarpSoundEdit.class).warp().value(),
                null);
    }
}
