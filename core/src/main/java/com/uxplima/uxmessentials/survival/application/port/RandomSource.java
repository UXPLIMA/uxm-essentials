package com.uxplima.uxmessentials.survival.application.port;

@FunctionalInterface
public interface RandomSource {

    int nextBounded(int bound);
}
