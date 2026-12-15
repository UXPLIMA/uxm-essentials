package com.uxplima.uxmessentials.staff.adapter;

import java.util.Optional;

import org.jspecify.annotations.NullMarked;

@NullMarked
public enum StaffGadget {
    VANISH("vanish"),

    EXAMINE("examine"),

    FREEZE("freeze"),

    COMPASS("compass"),

    FOLLOW("follow");

    private final String tag;

    StaffGadget(String tag) {
        this.tag = tag;
    }

    public String tag() {
        return tag;
    }

    public static Optional<StaffGadget> fromTag(String tag) {
        for (StaffGadget gadget : values()) {
            if (gadget.tag.equals(tag)) {
                return Optional.of(gadget);
            }
        }
        return Optional.empty();
    }
}
