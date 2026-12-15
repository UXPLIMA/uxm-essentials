package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.kits.application.CreateKit;
import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KitCreatePrompt {

    private final Messages messages;
    private final TextInput textInput;
    private final CreateKit createKit;
    private final KitRepository repository;
    private final KitSettingsView settingsView;

    public KitCreatePrompt(
            Messages messages,
            TextInput textInput,
            CreateKit createKit,
            KitRepository repository,
            KitSettingsView settingsView) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.createKit = Objects.requireNonNull(createKit, "createKit");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.settingsView = Objects.requireNonNull(settingsView, "settingsView");
    }

    public void start(Player player, PlayerRef viewer, Runnable reopen) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(reopen, "reopen");
        player.closeInventory();
        textInput.prompt(
                player,
                InputRequest.of("kit.create-name", KitsMessageKey.KIT_EDITOR_PROMPT_CREATE.key()),
                name -> onName(player, viewer, name, reopen),
                reopen);
    }

    private void onName(Player player, PlayerRef viewer, String name, Runnable reopen) {
        String clean = sanitizeId(name);
        if (clean.isEmpty() || !KitId.creatable(clean)) {
            player.sendMessage(StyledText.render(
                    messages.resolve(viewer, KitsMessageKey.KIT_EDITOR_ERROR_INVALID_NAME, java.util.Map.of())));
            reopen.run();
            return;
        }
        KitId id = KitId.of(clean);
        createKit.create(viewer, KitDefinition.builder().id(id).build());
        repository.find(id).ifPresent(kit -> settingsView.open(player, viewer, kit));
    }

    private static String sanitizeId(String name) {
        String clean = name.trim().toLowerCase(java.util.Locale.ROOT);
        return clean.contains(" ") ? "" : clean;
    }

    public BiConsumer<Player, PlayerRef> boundTo(BiConsumer<Player, PlayerRef> manager) {
        Objects.requireNonNull(manager, "manager");
        return (player, viewer) -> start(player, viewer, () -> manager.accept(player, viewer));
    }
}
