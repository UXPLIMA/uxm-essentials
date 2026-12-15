package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.network.BusTransport;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class LocalOnlyBusTransport implements BusTransport {

    @Override
    public void start(Consumer<byte[]> onFrame) {}

    @Override
    public void stop() {}

    @Override
    public void send(byte[] frame) {}

    @Override
    public boolean healthy() {
        return false;
    }
}
