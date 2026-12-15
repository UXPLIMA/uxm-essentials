package com.uxplima.uxmessentials.staff.application.port;

import com.uxplima.uxmessentials.staff.application.RemoteStaffChat;

public interface StaffChatNetwork {

    StaffChatNetwork NONE = chat -> {};

    void publish(RemoteStaffChat chat);
}
