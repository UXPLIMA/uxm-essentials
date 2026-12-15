package com.uxplima.uxmessentials.vaults.adapter.inbound.command;

import java.util.List;

import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.vaults.adapter.VaultServices;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VaultCommands {

    private VaultCommands() {}

    public static List<CommandRegistration> all(VaultServices services) {
        return List.of(new VaultCommand(services));
    }
}
