package com.uxplima.uxmessentials.shared.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;

public interface PlayerNotices {

    void tell(PlayerRef recipient, MessageLine line);
}
