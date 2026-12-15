package com.uxplima.uxmessentials.worlds.domain.event;

import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.worlds.domain.WorldName;

public sealed interface WorldEvent extends DomainEvent
        permits WorldCreated,
                WorldImported,
                WorldAdopted,
                WorldLoaded,
                WorldUnloaded,
                WorldUnregistered,
                WorldDeleted,
                WorldSettingChanged,
                WorldEntryDenied {

    WorldName name();
}
