package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.time.Duration;
import java.util.Collection;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.BedrockFormAnswerFrame;
import com.uxplima.uxmessentials.shared.network.BedrockPresenceFrame;
import com.uxplima.uxmessentials.shared.network.BusChannel;
import com.uxplima.uxmessentials.shared.network.BusSecret;
import com.uxplima.uxmessentials.shared.network.BusTransport;
import com.uxplima.uxmessentials.shared.network.FrameSeal;
import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import com.uxplima.uxmessentials.shared.network.NetworkMessageCodec;
import com.uxplima.uxmessentials.shared.network.ProxyConnectionFrame;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PluginMessagingTransport implements PluginMessageListener, BusTransport {

    private static final long NEVER = Long.MIN_VALUE;

    private final PluginChannel pluginChannel;
    private final Scheduler scheduler;
    private final String channel;
    private final OutboundFrames outbound;
    private final AtomicBoolean flushPending = new AtomicBoolean();
    private final OversizeFrameReport oversize;
    private final LongSupplier clock;
    private final Duration answerWindow;
    private final @Nullable FrameSeal seal;
    private final RefusedFrameReport refusals;
    private final CarrierReceipts receipts;

    private volatile boolean running;
    private volatile long lastHeardMillis = NEVER;
    private volatile boolean waitingForPlayer;
    private @Nullable Consumer<byte[]> onFrame;

    public PluginMessagingTransport(
            Plugin plugin,
            Scheduler scheduler,
            String channel,
            int outboundQueueSize,
            Duration answerWindow,
            BusSecret secret,
            CarrierReceipts receipts,
            Logger log) {
        this(
                new BukkitChannel(plugin, channel),
                scheduler,
                channel,
                outboundQueueSize,
                answerWindow,
                secret,
                receipts,
                log,
                System::currentTimeMillis);
    }

    PluginMessagingTransport(
            PluginChannel pluginChannel,
            Scheduler scheduler,
            String channel,
            int outboundQueueSize,
            Duration answerWindow,
            BusSecret secret,
            CarrierReceipts receipts,
            Logger log,
            LongSupplier clock) {
        Objects.requireNonNull(secret, "secret");
        this.receipts = Objects.requireNonNull(receipts, "receipts");
        this.oversize = new OversizeFrameReport(Objects.requireNonNull(log, "log"), clock);
        this.refusals = new RefusedFrameReport(log, clock);
        this.seal = secret.usable() ? new FrameSeal(secret, clock) : null;
        this.pluginChannel = Objects.requireNonNull(pluginChannel, "pluginChannel");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.channel = Objects.requireNonNull(channel, "channel");
        if (outboundQueueSize < 1) {
            throw new IllegalArgumentException("outboundQueueSize must be positive: " + outboundQueueSize);
        }
        this.outbound = new OutboundFrames(outboundQueueSize, new DroppedFrameReport(log, clock));
        this.clock = Objects.requireNonNull(clock, "clock");
        this.answerWindow = Objects.requireNonNull(answerWindow, "answerWindow");
    }

    @Override
    public void start(Consumer<byte[]> onFrame) {
        this.onFrame = Objects.requireNonNull(onFrame, "onFrame");
        if (seal == null) {
            return;
        }
        pluginChannel.open(this);
        running = true;
    }

    @Override
    public void stop() {
        if (!running) {
            return;
        }
        running = false;
        pluginChannel.close(this);
        outbound.clear();
        lastHeardMillis = NEVER;
        waitingForPlayer = false;
        refusals.reset();
    }

    @Override
    public void send(byte[] frame) {
        Objects.requireNonNull(frame, "frame");
        if (!running) {
            return;
        }
        int sealedLength = frame.length + FrameSeal.TRAILER_BYTES;
        if (sealedLength > BusChannel.MAX_FRAME_BYTES) {
            oversize.dropped(sealedLength);
            return;
        }
        outbound.add(frame);
        if (flushPending.compareAndSet(false, true)) {
            try {
                scheduler.onGlobal(this::flush);
            } catch (RuntimeException refused) {
                flushPending.set(false);
                throw refused;
            }
        }
    }

    @Override
    public boolean healthy() {
        return link().answeredWithin(clock.getAsLong(), answerWindow);
    }

    BusHealth.ProxyLink link() {
        long heard = lastHeardMillis;
        return new BusHealth.ProxyLink(
                seal != null,
                running,
                heard == NEVER ? OptionalLong.empty() : OptionalLong.of(heard),
                waitingForPlayer,
                refusals.count(),
                refusals.last());
    }

    @Override
    public void onPluginMessageReceived(String inboundChannel, Player carrier, byte[] frame) {
        if (running && channel.equals(inboundChannel)) {
            noteCarrier(carrier.getUniqueId(), frame);
        }
        received(inboundChannel, frame);
    }

    void noteCarrier(UUID carrier, byte[] sealed) {
        if (sealed.length <= FrameSeal.TRAILER_BYTES || !fromProxyPlugin(sealed)) {
            return;
        }
        try {
            switch (NetworkMessageCodec.decode(FrameSeal.frame(sealed))) {
                case ProxyConnectionFrame frame
                when frame.player().equals(carrier) -> receipts.received(frame.frameId(), carrier);
                case BedrockPresenceFrame frame
                when frame.player().equals(carrier) -> receipts.received(frame.frameId(), carrier);
                case BedrockFormAnswerFrame frame
                when frame.player().equals(carrier) -> receipts.received(frame.frameId(), carrier);
                default -> {}
            }
        } catch (RuntimeException unreadable) {
            // ignored
        }
    }

    static boolean fromProxyPlugin(byte[] frame) {
        return NetworkMessageCodec.isType(frame, NetworkMessage.MessageType.PROXY_CONNECTION)
                || NetworkMessageCodec.isType(frame, NetworkMessage.MessageType.BEDROCK_PRESENCE)
                || NetworkMessageCodec.isType(frame, NetworkMessage.MessageType.BEDROCK_FORM_ANSWER);
    }

    void received(String inboundChannel, byte[] frame) {
        Consumer<byte[]> sink = onFrame;
        FrameSeal check = seal;
        if (!running || sink == null || check == null || !channel.equals(inboundChannel)) {
            return;
        }
        byte[] copy = frame.clone();
        scheduler.async(() -> {
            if (!running) {
                return;
            }
            FrameSeal.Check verdict = check.check(copy);
            if (verdict != FrameSeal.Check.TRUSTED) {
                refusals.refused(verdict);
                return;
            }
            lastHeardMillis = clock.getAsLong();
            sink.accept(FrameSeal.frame(copy));
        });
    }

    private void flush() {
        flushPending.set(false);
        FrameSeal sealer = seal;
        if (sealer == null) {
            return;
        }
        Consumer<byte[]> carrier = pluginChannel.carrier();
        waitingForPlayer = carrier == null;
        if (carrier == null) {
            return;
        }
        for (byte[] frame = outbound.poll(); frame != null; frame = outbound.poll()) {
            carrier.accept(sealer.seal(frame));
        }
    }

    interface PluginChannel {

        void open(PluginMessageListener listener);

        void close(PluginMessageListener listener);

        @Nullable Consumer<byte[]> carrier();
    }

    private record BukkitChannel(Plugin plugin, String channel) implements PluginChannel {

        private BukkitChannel {
            Objects.requireNonNull(plugin, "plugin");
            Objects.requireNonNull(channel, "channel");
        }

        @Override
        public void open(PluginMessageListener listener) {
            plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, channel);
            plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, channel, listener);
        }

        @Override
        public void close(PluginMessageListener listener) {
            plugin.getServer().getMessenger().unregisterIncomingPluginChannel(plugin, channel, listener);
            plugin.getServer().getMessenger().unregisterOutgoingPluginChannel(plugin, channel);
        }

        @Override
        public @Nullable Consumer<byte[]> carrier() {
            Collection<? extends Player> online = plugin.getServer().getOnlinePlayers();
            if (online.isEmpty()) {
                return null;
            }
            Player player = online.iterator().next();
            return frame -> player.sendPluginMessage(plugin, channel, frame);
        }
    }
}
