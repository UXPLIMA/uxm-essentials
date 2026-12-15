package com.uxplima.uxmessentials.messaging.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class MailBox {

    private final PlayerRef recipient;
    private final List<MailItem> items;

    private MailBox(PlayerRef recipient, List<MailItem> items) {
        this.recipient = recipient;
        this.items = items;
    }

    public static MailBox empty(PlayerRef recipient) {
        return new MailBox(Objects.requireNonNull(recipient, "recipient"), List.of());
    }

    public static MailBox of(PlayerRef recipient, List<MailItem> stored) {
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(stored, "stored");
        List<MailItem> ordered = new ArrayList<>(stored);
        ordered.sort(Comparator.comparing(MailItem::sentAt).reversed());
        return new MailBox(recipient, List.copyOf(ordered));
    }

    public PlayerRef recipient() {
        return recipient;
    }

    public List<MailItem> items() {
        return items;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int size() {
        return items.size();
    }

    public long unreadCount() {
        return items.stream().filter(item -> !item.read()).count();
    }

    public boolean hasUnread() {
        return items.stream().anyMatch(item -> !item.read());
    }

    public MailBox with(MailItem item) {
        Objects.requireNonNull(item, "item");
        List<MailItem> next = new ArrayList<>(items);
        next.add(item);
        return MailBox.of(recipient, next);
    }

    public MailBox markAllRead() {
        List<MailItem> next = new ArrayList<>(items.size());
        for (MailItem item : items) {
            next.add(item.markRead());
        }
        return new MailBox(recipient, List.copyOf(next));
    }
}
