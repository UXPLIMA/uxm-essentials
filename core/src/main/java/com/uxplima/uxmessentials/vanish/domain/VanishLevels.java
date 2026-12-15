package com.uxplima.uxmessentials.vanish.domain;

public final class VanishLevels {

    public static final int NO_SEE_LEVEL = 0;

    private VanishLevels() {}

    public static boolean sees(int viewerSeeLevel, VanishLevel targetUseLevel) {
        java.util.Objects.requireNonNull(targetUseLevel, "targetUseLevel");
        return viewerSeeLevel >= targetUseLevel.level();
    }
}
