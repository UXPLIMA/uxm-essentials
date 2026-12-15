package com.uxplima.uxmessentials.guard.application.port;

import java.util.List;

import com.uxplima.uxmessentials.guard.domain.Region;

public interface GuardBackups {

    String write(List<Region> regions, String reason, int keep);

    List<Region> read(String name);

    List<String> list();
}
