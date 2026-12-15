package com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata;

import org.jspecify.annotations.Nullable;

public record SlotWrite(int slot, @Nullable TagPayload item) {}
