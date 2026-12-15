package com.uxplima.uxmessentials.shared.application.module;

import java.util.Optional;

@FunctionalInterface
public interface LoadCondition {

    Optional<String> unmetReason(ModuleContext probe);
}
