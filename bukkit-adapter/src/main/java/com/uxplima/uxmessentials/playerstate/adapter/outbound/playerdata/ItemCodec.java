package com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata;

import java.io.IOException;
import java.util.Optional;

import org.bukkit.inventory.ItemStack;

public interface ItemCodec {

    int dataVersion();

    Optional<ItemStack> decode(TagPayload compound) throws IOException;

    TagPayload encode(ItemStack item) throws IOException;
}
