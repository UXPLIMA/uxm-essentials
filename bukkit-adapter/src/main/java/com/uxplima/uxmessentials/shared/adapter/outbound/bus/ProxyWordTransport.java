package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.network.BusTransport;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class ProxyWordTransport implements BusTransport {

    private final PluginMessagingTransport channel;

    ProxyWordTransport(PluginMessagingTransport channel) {
        this.channel = Objects.requireNonNull(channel, "channel");
    }

    @Override
    public void start(Consumer<byte[]> onFrame) {
        Objects.requireNonNull(onFrame, "onFrame");
        channel.start(frame -> {
            if (PluginMessagingTransport.fromProxyPlugin(frame)) {
                onFrame.accept(frame);
            }
        });
    }

    @Override
    public void stop() {
        channel.stop();
    }

    @Override
    public void send(byte[] frame) {
        Objects.requireNonNull(frame, "frame");
    }

    @Override
    public boolean healthy() {
        return false;
    }
}
