package com.uxplima.uxmessentials.messaging.domain;

public record MailId(long value) {

    public static final long UNASSIGNED_VALUE = 0L;

    public static final MailId UNASSIGNED = new MailId(UNASSIGNED_VALUE);

    public static MailId of(long value) {
        if (value == UNASSIGNED_VALUE) {
            throw new IllegalArgumentException("mail id must be a positive assigned value");
        }
        return new MailId(value);
    }

    public boolean isAssigned() {
        return value != UNASSIGNED_VALUE;
    }
}
