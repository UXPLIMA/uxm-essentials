package com.uxplima.uxmessentials.teleport.application.port;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.domain.BiomeName;
import com.uxplima.uxmessentials.teleport.domain.RtpColumn;

public interface RtpPoolStore {

    void save(WorldRef world, Collection<RtpColumn> columns);

    List<RtpColumn> load(WorldRef world, int limit);

    List<RtpColumn> loadByBiome(WorldRef world, BiomeName biome, int limit);

    int deleteStale(Duration olderThan);

    int count(WorldRef world);
}
