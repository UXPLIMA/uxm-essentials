package com.uxplima.uxmessentials.shared.domain;

/**
 * A name a player typed (a warp, kit, jail, NPC or hologram name) that is blank once trimmed or longer than the
 * column that stores it. Input, not a bug: the command wrapper answers it with a line naming the limit and logs
 * nothing. Still an {@link IllegalArgumentException}, so a caller that already catches one keeps working.
 */
public final class InvalidNameException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    private final int maxLength;

    public InvalidNameException(String message, int maxLength) {
        super(message);
        this.maxLength = maxLength;
    }

    /** The longest name the type accepts. */
    public int maxLength() {
        return maxLength;
    }
}
