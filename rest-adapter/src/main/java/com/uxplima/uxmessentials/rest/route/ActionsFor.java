package com.uxplima.uxmessentials.rest.route;

import com.uxplima.uxmessentials.api.action.UxmActions;

@FunctionalInterface
public interface ActionsFor {

    UxmActions actingFor(String caller);
}
