package com.uxplima.uxmessentials.holograms.application.port;

import java.util.List;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface LeaderboardProvider {

    List<LeaderboardEntry> top(int limit);
}
