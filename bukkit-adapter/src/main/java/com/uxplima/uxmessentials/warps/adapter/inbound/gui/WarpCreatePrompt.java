package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.application.SetWarp;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpCreatePrompt {

    private final Messages messages;
    private final TextInput textInput;
    private final SetWarp setWarp;
    private final WarpEditorView editorView;

    public WarpCreatePrompt(Messages messages, TextInput textInput, SetWarp setWarp, WarpEditorView editorView) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.setWarp = Objects.requireNonNull(setWarp, "setWarp");
        this.editorView = Objects.requireNonNull(editorView, "editorView");
    }

    public void start(Player player, PlayerRef viewer, Runnable reopen) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(reopen, "reopen");
        player.closeInventory();
        textInput.prompt(
                player,
                InputRequest.of("warp.create-name", WarpsMessageKey.WARP_MANAGER_CREATE_PROMPT.key()),
                name -> onName(player, viewer, name, reopen),
                reopen);
    }

    private void onName(Player player, PlayerRef viewer, String name, Runnable reopen) {
        String clean = name.trim();
        if (clean.isEmpty() || clean.contains(" ")) {
            player.sendMessage(StyledText.render(
                    messages.resolve(viewer, WarpsMessageKey.WARP_MANAGER_ERROR_INVALID_NAME, Map.of())));
            reopen.run();
            return;
        }
        var location = Objects.requireNonNull(player.getLocation(), "player location");
        setWarp.set(viewer, WarpName.of(clean), BukkitRefs.toPosition(location));
        editorView.open(player, viewer, clean, null);
    }

    public BiConsumer<Player, PlayerRef> boundTo(BiConsumer<Player, PlayerRef> manager) {
        Objects.requireNonNull(manager, "manager");
        return (player, viewer) -> start(player, viewer, () -> manager.accept(player, viewer));
    }
}
