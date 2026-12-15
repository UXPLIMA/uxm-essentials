package com.uxplima.uxmessentials.servertweaks.application;

import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.uxplima.uxmessentials.servertweaks.domain.SignedChatDirective;
import com.uxplima.uxmessentials.servertweaks.domain.SignedSource;
import com.uxplima.uxmessentials.servertweaks.domain.SignedVelocityFrame;

public final class SignedDirectiveQueue {

    static final int MAX_PENDING_PER_KEY = 16;

    private final ConcurrentHashMap<Key, Queue<SignedChatDirective>> pending = new ConcurrentHashMap<>();

    public void offer(SignedVelocityFrame frame) {
        Objects.requireNonNull(frame, "frame");
        Queue<SignedChatDirective> queue =
                pending.computeIfAbsent(new Key(frame.player(), frame.source()), k -> new ConcurrentLinkedQueue<>());
        queue.add(frame.directive());
        while (queue.size() > MAX_PENDING_PER_KEY) {
            queue.poll();
        }
    }

    public Optional<SignedChatDirective> poll(UUID player, SignedSource source) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(source, "source");
        Queue<SignedChatDirective> queue = pending.get(new Key(player, source));
        return queue == null ? Optional.empty() : Optional.ofNullable(queue.poll());
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        for (SignedSource source : SignedSource.values()) {
            pending.remove(new Key(player, source));
        }
    }

    public void clear() {
        pending.clear();
    }

    private record Key(UUID player, SignedSource source) {}
}
