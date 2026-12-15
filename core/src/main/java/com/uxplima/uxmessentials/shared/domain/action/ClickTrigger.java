package com.uxplima.uxmessentials.shared.domain.action;

public enum ClickTrigger {
    LEFT_CLICK,

    RIGHT_CLICK,

    ANY;

    public boolean matches(boolean attack) {
        return switch (this) {
            case LEFT_CLICK -> attack;
            case RIGHT_CLICK -> !attack;
            case ANY -> true;
        };
    }
}
