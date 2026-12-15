package com.uxplima.uxmessentials.moderation.application.port;

import java.util.Set;

public interface CommandNames {

    CommandNames NONE = word -> Set.of();

    Set<String> namesOf(String word);
}
