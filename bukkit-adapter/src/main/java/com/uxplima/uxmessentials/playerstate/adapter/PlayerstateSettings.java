package com.uxplima.uxmessentials.playerstate.adapter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.WorldCommandPolicy;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerstateSettings {

    private static final String COMMAND_BLOCKS = "world-command-blocks";
    private static final String NO_FLY_WORLDS = "no-fly-worlds";
    private static final String PLAYTIME_TRACKING = "playtime.tracking";
    private static final String PLAYTIME_SAMPLE_SECONDS = "playtime.sample-seconds";
    private static final String PLAYTIME_IMPORT_ON_JOIN = "playtime.import-on-join";

    private static final int DEFAULT_SAMPLE_SECONDS = 60;

    private final WorldCommandPolicy worldCommandPolicy;
    private final List<String> noFlyWorlds;
    private final boolean playtimeTracking;
    private final int playtimeSampleSeconds;
    private final boolean playtimeImportOnJoin;

    public PlayerstateSettings(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        this.worldCommandPolicy = new WorldCommandPolicy(readCommandBlocks(config));
        this.noFlyWorlds = config.getStringList(NO_FLY_WORLDS, List.of());
        this.playtimeTracking = config.getBoolean(PLAYTIME_TRACKING, true);
        this.playtimeSampleSeconds = Math.max(1, config.getInt(PLAYTIME_SAMPLE_SECONDS, DEFAULT_SAMPLE_SECONDS));
        this.playtimeImportOnJoin = config.getBoolean(PLAYTIME_IMPORT_ON_JOIN, false);
    }

    public boolean playtimeTracking() {
        return playtimeTracking;
    }

    public int playtimeSampleSeconds() {
        return playtimeSampleSeconds;
    }

    public boolean playtimeImportOnJoin() {
        return playtimeImportOnJoin;
    }

    public WorldCommandPolicy worldCommandPolicy() {
        return worldCommandPolicy;
    }

    public List<String> noFlyWorlds() {
        return noFlyWorlds;
    }

    private static Map<String, List<String>> readCommandBlocks(ConfigStore config) {
        Map<String, List<String>> blocks = new LinkedHashMap<>();
        for (String world : config.getKeys(COMMAND_BLOCKS)) {
            blocks.put(world, config.getStringList(COMMAND_BLOCKS + "." + world, List.of()));
        }
        return blocks;
    }
}
