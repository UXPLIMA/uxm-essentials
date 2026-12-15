package com.uxplima.uxmessentials.vote.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ReminderPreferences {

    boolean wantsReminders(PlayerRef who);

    boolean toggle(PlayerRef who);
}
