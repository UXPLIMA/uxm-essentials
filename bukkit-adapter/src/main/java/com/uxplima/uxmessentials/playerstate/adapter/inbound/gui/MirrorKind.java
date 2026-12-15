package com.uxplima.uxmessentials.playerstate.adapter.inbound.gui;

import org.jspecify.annotations.NullMarked;

@NullMarked
enum MirrorKind {
    INVENTORY(MirrorWindow.INVSEE_SPEC_ID, MirrorWindow.INVSEE_REGION, InvseeLayout.SLOT_COUNT),

    ENDER(MirrorWindow.ENDERSEE_SPEC_ID, MirrorWindow.ENDERSEE_REGION, EnderLayout.SIZE);

    private final String specId;
    private final String regionId;
    private final int slotCount;

    MirrorKind(String specId, String regionId, int slotCount) {
        this.specId = specId;
        this.regionId = regionId;
        this.slotCount = slotCount;
    }

    String specId() {
        return specId;
    }

    String regionId() {
        return regionId;
    }

    String label() {
        return this == INVENTORY ? "inventory" : "ender_chest";
    }

    int slotCount() {
        return slotCount;
    }
}
