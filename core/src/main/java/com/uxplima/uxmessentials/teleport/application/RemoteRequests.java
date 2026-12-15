package com.uxplima.uxmessentials.teleport.application;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.domain.RequestId;
import com.uxplima.uxmessentials.teleport.domain.TeleportRequest;

public interface RemoteRequests {

    RemoteRequests NONE = new RemoteRequests() {
        @Override
        public boolean isRemote(RequestId id) {
            return false;
        }

        @Override
        public void accepted(TeleportRequest request) {}

        @Override
        public void denied(TeleportRequest request) {}

        @Override
        public void expired(TeleportRequest request) {}

        @Override
        public boolean cancelOutgoing(PlayerRef requester) {
            return false;
        }
    };

    boolean isRemote(RequestId id);

    void accepted(TeleportRequest request);

    void denied(TeleportRequest request);

    void expired(TeleportRequest request);

    boolean cancelOutgoing(PlayerRef requester);
}
