package com.uxplima.uxmessentials.teleport.domain.event;

/**
 * A world spawn or the main spawn was set or removed: {@code /setspawn}, {@code /setmainspawn} or
 * {@code /removespawn}. It carries nothing, since whoever shows spawns reads them again from where they are kept.
 */
public record SpawnChanged() implements TeleportEvent {}
