package com.uxplima.uxmessentials.staff.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum StaffMessageKey implements MessageKey {
    STAFF_MODE_ON("staff.mode.on"),
    STAFF_MODE_OFF("staff.mode.off"),
    STAFF_MODE_ALREADY("staff.mode.already"),

    STAFF_MODE_RECOVERED("staff.mode.recovered"),

    STAFF_ALERT_ENTER("staff.alert.enter"),
    STAFF_ALERT_EXIT("staff.alert.exit"),

    STAFF_CHAT_FORMAT("staff.chat.format"),
    STAFF_CHAT_FORMAT_REMOTE("staff.chat.format-remote"),

    STAFF_EXAMINE_INFO("staff.examine.info"),

    STAFF_EXAMINE_TITLE("staff.examine.title"),

    STAFF_GADGET_NO_TARGET("staff.gadget.no-target"),

    STAFF_TELEPORTED("staff.teleported"),
    STAFF_TELEPORT_FAILED("staff.teleport.failed"),

    STAFF_FOLLOW_ON("staff.follow.on"),
    STAFF_FOLLOW_OFF("staff.follow.off"),
    STAFF_FOLLOW_ENDED("staff.follow.ended"),

    STAFF_NAVIGATOR_TITLE("staff.navigator.title"),

    STAFF_LIST_TITLE("staff.list.title"),
    STAFF_LIST_EMPTY("staff.list.empty"),

    STAFF_GADGET_VANISH("staff.gadget.vanish"),
    STAFF_GADGET_EXAMINE("staff.gadget.examine"),
    STAFF_GADGET_FREEZE("staff.gadget.freeze"),
    STAFF_GADGET_COMPASS("staff.gadget.compass"),
    STAFF_GADGET_FOLLOW("staff.gadget.follow");

    private final String key;

    StaffMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
