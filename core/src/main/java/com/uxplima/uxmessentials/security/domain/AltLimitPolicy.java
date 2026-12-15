package com.uxplima.uxmessentials.security.domain;

public record AltLimitPolicy(int maxAccountsPerIp) {

    public boolean unlimited() {
        return maxAccountsPerIp <= 0;
    }

    public Decision evaluate(int accountsOnIp) {
        if (unlimited()) {
            return Decision.ALLOW;
        }
        return accountsOnIp > maxAccountsPerIp ? Decision.DENY : Decision.ALLOW;
    }

    public enum Decision {
        ALLOW,

        DENY
    }
}
