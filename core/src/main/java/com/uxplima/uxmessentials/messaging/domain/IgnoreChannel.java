package com.uxplima.uxmessentials.messaging.domain;

public enum IgnoreChannel {
    MESSAGE {
        @Override
        boolean blockedBy(IgnoreScope scope) {
            return scope.blocksMessages();
        }
    },

    MAIL {
        @Override
        boolean blockedBy(IgnoreScope scope) {
            return scope.blocksMail();
        }
    },

    REQUEST {
        @Override
        boolean blockedBy(IgnoreScope scope) {
            return scope.blocksRequests();
        }
    };

    abstract boolean blockedBy(IgnoreScope scope);
}
