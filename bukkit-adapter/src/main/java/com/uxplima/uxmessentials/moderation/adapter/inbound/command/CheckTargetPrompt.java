package com.uxplima.uxmessentials.moderation.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class CheckTargetPrompt {

    private final ModerationServices services;
    private final TextInput textInput;
    private final Scheduler scheduler;
    private final Messages messages;
    private final MessageSink sink;
    private final String inputKey;
    private final MessageKey promptKey;
    private final BiConsumer<PlayerRef, PlayerRef> check;

    CheckTargetPrompt(
            ModerationServices services,
            TextInput textInput,
            Scheduler scheduler,
            Messages messages,
            MessageSink sink,
            String inputKey,
            MessageKey promptKey,
            BiConsumer<PlayerRef, PlayerRef> check) {
        this.services = Objects.requireNonNull(services, "services");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.inputKey = Objects.requireNonNull(inputKey, "inputKey");
        this.promptKey = Objects.requireNonNull(promptKey, "promptKey");
        this.check = Objects.requireNonNull(check, "check");
    }

    void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        PlayerRef actor = BukkitRefs.toRef(viewer);
        textInput.prompt(
                viewer,
                InputRequest.of(inputKey, promptKey.key()),
                name -> {
                    if (!name.isBlank()) {
                        checkByName(actor, name);
                    }
                },
                () -> {});
    }

    void checkByName(PlayerRef actor, String name) {
        String typed = name.strip();
        scheduler.async(() -> {
            NameMatch match = services.targets().resolve(typed);
            Optional<PlayerRef> target = match.player();
            if (target.isEmpty()) {
                MessageLine miss =
                        match.miss(ModerationCommandSupport.UNKNOWN_PLAYER, java.util.Map.of("player", typed));
                sink.deliver(actor, messages.resolve(actor, miss.key(), miss.args()));
                return;
            }
            check.accept(actor, target.get());
        });
    }
}
