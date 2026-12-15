package com.uxplima.uxmessentials.npc.adapter.outbound;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record LookAngles(float yaw, float pitch) {

    public static LookAngles facing(
            double fromX, double fromY, double fromZ, double toX, double toY, double toZ, float currentYaw) {
        double dx = toX - fromX;
        double dy = toY - fromY;
        double dz = toZ - fromZ;
        double horizontal = Math.sqrt((dx * dx) + (dz * dz));
        float yaw = horizontal < 1.0e-4 ? currentYaw : (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) Math.toDegrees(Math.atan2(-dy, horizontal));
        return new LookAngles(yaw, pitch);
    }
}
