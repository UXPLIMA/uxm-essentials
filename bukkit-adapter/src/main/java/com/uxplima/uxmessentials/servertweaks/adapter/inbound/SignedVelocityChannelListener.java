package com.uxplima.uxmessentials.servertweaks.adapter.inbound;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

import com.uxplima.uxmessentials.servertweaks.application.SignedDirectiveQueue;
import com.uxplima.uxmessentials.servertweaks.domain.SignedVelocityFrame;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SignedVelocityChannelListener implements PluginMessageListener {

    public static final String CHANNEL = "signedvelocity:main";

    private final SignedDirectiveQueue queue;
    private final Logger log;

    public SignedVelocityChannelListener(SignedDirectiveQueue queue, Logger log) {
        this.queue = Objects.requireNonNull(queue, "queue");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public void onPluginMessageReceived(String channel, Player carrier, byte[] message) {
        if (!CHANNEL.equals(channel)) {
            return;
        }
        try {
            queue.offer(SignedVelocityFrame.decode(message));
        } catch (IllegalArgumentException | java.io.UncheckedIOException malformed) {
            log.warn("dropping malformed SignedVelocity frame: {}", malformed.toString());
        }
    }
}
