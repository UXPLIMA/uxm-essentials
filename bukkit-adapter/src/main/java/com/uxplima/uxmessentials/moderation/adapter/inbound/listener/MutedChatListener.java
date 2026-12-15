package com.uxplima.uxmessentials.moderation.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import io.papermc.paper.event.player.AsyncChatEvent;

import com.uxplima.uxmessentials.messaging.application.port.MuteAnswer;
import com.uxplima.uxmessentials.messaging.application.port.MutePolicy;
import com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MutedChatListener implements Listener {

    private final MutePolicy fresh;
    private final MutePolicy kept;
    private final Predicate<PlayerRef> exempt;
    private final Messages messages;
    private final MessageSink sink;

    public MutedChatListener(
            MutePolicy fresh, MutePolicy kept, Predicate<PlayerRef> exempt, Messages messages, MessageSink sink) {
        this.fresh = Objects.requireNonNull(fresh, "fresh");
        this.kept = Objects.requireNonNull(kept, "kept");
        this.exempt = Objects.requireNonNull(exempt, "exempt");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        PlayerRef speaker = BukkitRefs.toRef(event.getPlayer());
        MuteAnswer mute = (event.isAsynchronous() ? fresh : kept).check(speaker);
        if (mute == MuteAnswer.NOT_MUTED || exempt.test(speaker)) {
            return;
        }
        event.setCancelled(true);
        MessageKey why = mute == MuteAnswer.MUTED
                ? ModerationMessageKey.MUTED_CHAT_BLOCKED
                : MessagingMessageKey.MSG_MUTE_UNCHECKED;
        sink.deliver(speaker, messages.resolve(speaker, why, Map.of()));
    }
}
