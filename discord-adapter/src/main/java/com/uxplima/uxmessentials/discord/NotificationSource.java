package com.uxplima.uxmessentials.discord;

public interface NotificationSource {

    @FunctionalInterface
    interface Listener {
        void onNotice(AuditNotice notice);
    }

    Subscription subscribe(Listener listener);

    @FunctionalInterface
    interface Subscription extends AutoCloseable {
        @Override
        void close();
    }
}
