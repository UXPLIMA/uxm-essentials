package com.uxplima.uxmessentials.customcommands.application.port;

import com.uxplima.uxmessentials.customcommands.application.RunOutcome;
import com.uxplima.uxmessentials.customcommands.domain.CustomCommand;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface RunFeedback {

    void report(PlayerRef who, CustomCommand command, RunOutcome outcome);
}
