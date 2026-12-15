package com.uxplima.uxmessentials.teleport.application;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.domain.RtpColumn;

public interface RtpPoolSink {

    void record(RtpColumn column);

    void flush(WorldRef world);

    RtpPoolSink NONE = new RtpPoolSink() {
        @Override
        public void record(RtpColumn column) {}

        @Override
        public void flush(WorldRef world) {}
    };
}
