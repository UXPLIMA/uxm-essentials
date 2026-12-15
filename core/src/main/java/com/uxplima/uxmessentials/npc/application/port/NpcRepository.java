package com.uxplima.uxmessentials.npc.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcName;

public interface NpcRepository {

    Optional<Npc> find(NpcName name);

    List<Npc> all();

    boolean exists(NpcName name);

    void save(Npc npc);

    void delete(NpcName name);
}
