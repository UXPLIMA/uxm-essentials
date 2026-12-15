package com.uxplima.uxmessentials.tablist.adapter.outbound;

import java.util.Optional;

import com.uxplima.uxmlib.packet.tablist.TabSkin;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface MojangProfileSource {

    Optional<TabSkin> onlineTexture(String name);

    Optional<TabSkin> fetchTexture(String name);
}
