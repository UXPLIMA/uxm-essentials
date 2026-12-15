package com.uxplima.uxmessentials.shared.application.command;

import java.util.List;

import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;

final class SharedCommandSpecs {

    private SharedCommandSpecs() {}

    static List<CommandSpec> all() {
        return List.of(
                CommandSpec.shared("backup", SharedPermissions.ADMIN_BACKUP),
                CommandSpec.shared("help", SharedPermissions.HELP),
                CommandSpec.shared("lang", SharedPermissions.LANG_USE),
                CommandSpec.shared("uxmess", SharedPermissions.ADMIN, "uxmessentials", "uxe"));
    }
}
