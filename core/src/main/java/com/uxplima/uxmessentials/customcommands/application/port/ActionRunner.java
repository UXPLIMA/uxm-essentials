package com.uxplima.uxmessentials.customcommands.application.port;

import com.uxplima.uxmessentials.customcommands.domain.ActionChain;
import com.uxplima.uxmessentials.customcommands.domain.ChainArguments;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ActionRunner {

    void run(PlayerRef actor, ActionChain chain, ChainArguments arguments);
}
