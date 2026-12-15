package com.uxplima.uxmessentials.staff.application.port;

import java.util.List;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface StaffChannel {

    StaffChannel NONE = new StaffChannel() {
        @Override
        public void send(PlayerRef from, List<PlayerRef> recipients, String message) {}

        @Override
        public void sendRemote(String server, PlayerRef from, List<PlayerRef> recipients, String message) {}

        @Override
        public List<PlayerRef> onlineStaff() {
            return List.of();
        }
    };

    void send(PlayerRef from, List<PlayerRef> recipients, String message);

    void sendRemote(String server, PlayerRef from, List<PlayerRef> recipients, String message);

    List<PlayerRef> onlineStaff();
}
