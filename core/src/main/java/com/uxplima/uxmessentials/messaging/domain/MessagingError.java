package com.uxplima.uxmessentials.messaging.domain;

public enum MessagingError {
    TARGET_OFFLINE(MessagingMessageKey.MSG_TARGET_OFFLINE),

    TARGET_HIDDEN(MessagingMessageKey.MSG_TARGET_OFFLINE),

    SELF(MessagingMessageKey.MSG_SELF),

    MAIL_SELF(MessagingMessageKey.MAIL_SELF),

    TARGET_TOGGLED_OFF(MessagingMessageKey.MSG_TOGGLED_OFF),

    SENDER_MUTED(MessagingMessageKey.MSG_MUTED),

    MUTE_UNCHECKED(MessagingMessageKey.MSG_MUTE_UNCHECKED),

    IGNORED(MessagingMessageKey.MSG_IGNORED),

    NO_REPLY_TARGET(MessagingMessageKey.MSG_NO_REPLY_TARGET),

    IGNORE_SELF(MessagingMessageKey.IGNORE_SELF),

    NOT_IGNORED(MessagingMessageKey.IGNORE_NOT_IGNORED),

    MAILBOX_EMPTY(MessagingMessageKey.MAIL_EMPTY);

    private final MessagingMessageKey messageKey;

    MessagingError(MessagingMessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public MessagingMessageKey messageKey() {
        return messageKey;
    }
}
