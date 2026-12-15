package com.uxplima.uxmessentials.communication.application.port;

@FunctionalInterface
public interface RandomSource {

    int nextBounded(int bound);
}
