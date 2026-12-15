package com.uxplima.uxmessentials.economy.application.port;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ProviderLane {

    <T> List<T> each(List<PlayerRef> owners, Function<PlayerRef, T> work, T notRun);

    static ProviderLane inPlace() {
        return new ProviderLane() {
            @Override
            public <T> List<T> each(List<PlayerRef> owners, Function<PlayerRef, T> work, T notRun) {
                List<T> results = new ArrayList<>(owners.size());
                for (PlayerRef owner : owners) {
                    results.add(work.apply(owner));
                }
                return results;
            }
        };
    }
}
