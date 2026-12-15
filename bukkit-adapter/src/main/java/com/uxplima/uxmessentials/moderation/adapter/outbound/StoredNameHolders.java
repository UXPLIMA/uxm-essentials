package com.uxplima.uxmessentials.moderation.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.moderation.application.port.NameHolders;
import com.uxplima.uxmessentials.shared.application.port.PlayerNameRepository;
import com.uxplima.uxmessentials.shared.domain.NameCase;
import com.uxplima.uxmessentials.shared.domain.PlayerName;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StoredNameHolders implements NameHolders {

    static final int MOST_HOLDERS = 32;

    private final PlayerNameRepository names;
    private final Supplier<NameCase> nameCase;

    public StoredNameHolders(PlayerNameRepository names, Supplier<NameCase> nameCase) {
        this.names = Objects.requireNonNull(names, "names");
        this.nameCase = Objects.requireNonNull(nameCase, "nameCase");
    }

    @Override
    public List<PlayerRef> underName(String name) {
        Objects.requireNonNull(name, "name");
        if (nameCase.get() != NameCase.SENSITIVE) {
            return List.of();
        }
        return names.underName(name, MOST_HOLDERS).stream().map(PlayerName::ref).toList();
    }
}
