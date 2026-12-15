package com.uxplima.uxmessentials.guard.domain.engine;

import java.util.Comparator;

final class Precedence {

    private Precedence() {}

    static final Comparator<CompiledRegion> ORDER = Comparator.comparingInt(
                    (CompiledRegion r) -> -r.region().priority())
            .thenComparingLong(r -> r.region().shape().volume())
            .thenComparing(r -> r.region().id());
}
