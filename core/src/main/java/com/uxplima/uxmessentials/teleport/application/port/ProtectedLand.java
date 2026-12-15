package com.uxplima.uxmessentials.teleport.application.port;

import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
@FunctionalInterface
public interface ProtectedLand {

    boolean isProtected(Position where);

    ProtectedLand NONE = where -> false;
}
