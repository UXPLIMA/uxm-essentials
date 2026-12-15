package com.uxplima.uxmessentials.shared.application.port;

import com.uxplima.uxmessentials.shared.domain.DomainProposal;

public interface DomainGate {

    boolean allows(DomainProposal proposal);

    static DomainGate allowAll() {
        return proposal -> true;
    }
}
