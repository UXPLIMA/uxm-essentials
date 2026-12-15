package com.uxplima.uxmessentials.persistence.staff;

import java.util.List;
import java.util.UUID;

public record StaffLoadoutAdoption(int moved, List<UUID> leftBehind) {

    public StaffLoadoutAdoption {
        leftBehind = List.copyOf(leftBehind);
    }
}
