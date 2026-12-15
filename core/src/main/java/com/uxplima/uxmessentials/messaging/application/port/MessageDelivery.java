package com.uxplima.uxmessentials.messaging.application.port;

import com.uxplima.uxmessentials.messaging.domain.MailItem;
import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface MessageDelivery {

    void deliverMessage(PlayerRef sender, PlayerRef recipient, MessageBody body);

    void echoSent(PlayerRef sender, PlayerRef recipient, MessageBody body);

    void notifyNewMail(PlayerRef recipient, String senderName);

    void notifyUnreadMail(PlayerRef recipient, long unread);

    void deliverMailLine(PlayerRef reader, MailItem item);

    void deliverHelpOp(PlayerRef requester, PlayerRef viewer, MessageBody body);

    void deliverRemoteHelpOp(PlayerRef requester, String server, PlayerRef viewer, MessageBody body);

    void deliverSpy(PlayerRef observer, PlayerRef sender, PlayerRef recipient, MessageBody body);
}
