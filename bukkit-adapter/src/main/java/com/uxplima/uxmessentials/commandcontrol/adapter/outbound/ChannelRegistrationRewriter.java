package com.uxplima.uxmessentials.commandcontrol.adapter.outbound;

import com.uxplima.uxmessentials.commandcontrol.domain.ChannelHidePolicy;
import com.uxplima.uxmlib.pipeline.PacketVerdict;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface ChannelRegistrationRewriter {

    PacketVerdict rewrite(Object outboundPacket, ChannelHidePolicy policy);
}
