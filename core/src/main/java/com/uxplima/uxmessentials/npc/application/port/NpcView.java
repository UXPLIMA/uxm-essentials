package com.uxplima.uxmessentials.npc.application.port;

import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcName;

public interface NpcView {

    void render(Npc npc);

    void despawn(NpcName name);
}
