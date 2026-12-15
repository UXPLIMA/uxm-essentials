package com.uxplima.uxmessentials.shared.network;

public final class BusChannel {

    public static final String NAMESPACE = "uxmessentials";

    public static final String NAME = "bus_v1";

    public static final String FULL = NAMESPACE + ":" + NAME;

    public static final int MAX_FRAME_BYTES = 32_767;

    private BusChannel() {}
}
