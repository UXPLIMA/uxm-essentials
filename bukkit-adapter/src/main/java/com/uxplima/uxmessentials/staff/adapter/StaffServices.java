package com.uxplima.uxmessentials.staff.adapter;

import java.util.Objects;

import com.uxplima.uxmessentials.staff.adapter.outbound.StaffModeStoreImpl;
import com.uxplima.uxmessentials.staff.application.EnterStaffMode;
import com.uxplima.uxmessentials.staff.application.ExitStaffMode;
import com.uxplima.uxmessentials.staff.application.RecoverStaffLoadout;
import com.uxplima.uxmessentials.staff.application.SendStaffChat;
import com.uxplima.uxmessentials.staff.application.port.StaffInspector;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record StaffServices(
        EnterStaffMode enter,
        ExitStaffMode exit,
        RecoverStaffLoadout recover,
        SendStaffChat staffChat,
        StaffInspector inspector,
        StaffModeStoreImpl store) {

    public StaffServices {
        Objects.requireNonNull(enter, "enter");
        Objects.requireNonNull(exit, "exit");
        Objects.requireNonNull(recover, "recover");
        Objects.requireNonNull(staffChat, "staffChat");
        Objects.requireNonNull(inspector, "inspector");
        Objects.requireNonNull(store, "store");
    }
}
