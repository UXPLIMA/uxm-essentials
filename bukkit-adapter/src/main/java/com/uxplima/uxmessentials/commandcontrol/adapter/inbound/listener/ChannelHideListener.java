package com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.ChannelRegistrationRewriter;
import com.uxplima.uxmessentials.commandcontrol.domain.ChannelHidePolicy;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.pipeline.PacketListener;
import com.uxplima.uxmlib.pipeline.PacketVerdict;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ChannelHideListener implements PacketListener {

    private final ChannelRegistrationRewriter rewriter;
    private final ChannelHidePolicy policy;
    private final Logger log;

    public ChannelHideListener(ChannelRegistrationRewriter rewriter, ChannelHidePolicy policy, Logger log) {
        this.rewriter = Objects.requireNonNull(rewriter, "rewriter");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public PacketVerdict onSend(@Nullable UUID player, Object packet) {
        try {
            return rewriter.rewrite(packet, policy);
        } catch (RuntimeException failure) {
            log.error("plugin-channel hider verdict failed; forwarding original packet", failure);
            return PacketVerdict.pass();
        }
    }
}
