package com.uxplima.uxmessentials.messaging.application.port;

import com.uxplima.uxmessentials.messaging.application.RemoteAnswer;
import com.uxplima.uxmessentials.messaging.application.RemoteHelpOp;
import com.uxplima.uxmessentials.messaging.application.RemoteMail;
import com.uxplima.uxmessentials.messaging.application.RemoteMessage;

public interface MessagingNetwork {

    MessagingNetwork NONE = new MessagingNetwork() {
        @Override
        public void send(RemoteMessage message) {}

        @Override
        public void answer(RemoteAnswer answer) {}

        @Override
        public void raise(RemoteHelpOp helpOp) {}

        @Override
        public void announce(RemoteMail mail) {}
    };

    void send(RemoteMessage message);

    void answer(RemoteAnswer answer);

    void raise(RemoteHelpOp helpOp);

    void announce(RemoteMail mail);
}
