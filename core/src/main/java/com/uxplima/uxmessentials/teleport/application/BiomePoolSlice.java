package com.uxplima.uxmessentials.teleport.application;

import java.util.List;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.domain.BiomeName;
import com.uxplima.uxmessentials.teleport.domain.RtpColumn;

@FunctionalInterface
public interface BiomePoolSlice {

    List<RtpColumn> load(WorldRef world, BiomeName biome, int limit);

    BiomePoolSlice EMPTY = (world, biome, limit) -> List.of();
}
