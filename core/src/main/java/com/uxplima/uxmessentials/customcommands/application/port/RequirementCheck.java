package com.uxplima.uxmessentials.customcommands.application.port;

import java.util.List;
import java.util.Map;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface RequirementCheck {

    boolean passes(PlayerRef actor, List<String> requirements, Map<String, String> arguments);
}
