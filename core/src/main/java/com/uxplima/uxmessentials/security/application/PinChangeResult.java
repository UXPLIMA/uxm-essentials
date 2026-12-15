package com.uxplima.uxmessentials.security.application;

public enum PinChangeResult {
    CHANGED,

    NOT_SET,

    INVALID_PIN,

    LOCKED_OUT,

    TOO_SHORT,

    TOO_LONG,

    NOT_NUMERIC,

    BLOCKED,

    BUSY
}
