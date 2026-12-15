package com.uxplima.uxmessentials.shared.network;

import java.util.function.Consumer;

public interface BusTransport {

    void start(Consumer<byte[]> onFrame);

    void stop();

    void send(byte[] frame);

    boolean healthy();
}
