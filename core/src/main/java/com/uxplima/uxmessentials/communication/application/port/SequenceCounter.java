package com.uxplima.uxmessentials.communication.application.port;

public interface SequenceCounter {

    int next(String channel);
}
