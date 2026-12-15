package com.uxplima.uxmessentials.messaging.adapter;

import java.util.Objects;

import com.uxplima.uxmessentials.messaging.application.ClearMail;
import com.uxplima.uxmessentials.messaging.application.HelpOp;
import com.uxplima.uxmessentials.messaging.application.Ignore;
import com.uxplima.uxmessentials.messaging.application.ListIgnores;
import com.uxplima.uxmessentials.messaging.application.MsgToggle;
import com.uxplima.uxmessentials.messaging.application.ReadMail;
import com.uxplima.uxmessentials.messaging.application.RelayPrivateMessage;
import com.uxplima.uxmessentials.messaging.application.Reply;
import com.uxplima.uxmessentials.messaging.application.ReplyToggle;
import com.uxplima.uxmessentials.messaging.application.SendMail;
import com.uxplima.uxmessentials.messaging.application.SendMailToAll;
import com.uxplima.uxmessentials.messaging.application.SendMessage;
import com.uxplima.uxmessentials.messaging.application.SocialSpy;
import com.uxplima.uxmessentials.messaging.application.Unignore;
import com.uxplima.uxmessentials.messaging.application.port.VanishVisibility;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record MessagingServices(
        SendMessage sendMessage,
        RelayPrivateMessage relay,
        Reply reply,
        SendMail sendMail,
        SendMailToAll sendMailToAll,
        ReadMail readMail,
        ClearMail clearMail,
        MsgToggle msgToggle,
        ReplyToggle replyToggle,
        Ignore ignore,
        Unignore unignore,
        ListIgnores listIgnores,
        SocialSpy socialSpy,
        HelpOp helpOp,
        PlayerLookup players,
        VanishVisibility vanish,
        Scheduler scheduler) {

    public MessagingServices {
        Objects.requireNonNull(sendMessage, "sendMessage");
        Objects.requireNonNull(relay, "relay");
        Objects.requireNonNull(reply, "reply");
        Objects.requireNonNull(sendMail, "sendMail");
        Objects.requireNonNull(sendMailToAll, "sendMailToAll");
        Objects.requireNonNull(readMail, "readMail");
        Objects.requireNonNull(clearMail, "clearMail");
        Objects.requireNonNull(msgToggle, "msgToggle");
        Objects.requireNonNull(replyToggle, "replyToggle");
        Objects.requireNonNull(ignore, "ignore");
        Objects.requireNonNull(unignore, "unignore");
        Objects.requireNonNull(listIgnores, "listIgnores");
        Objects.requireNonNull(socialSpy, "socialSpy");
        Objects.requireNonNull(helpOp, "helpOp");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(vanish, "vanish");
        Objects.requireNonNull(scheduler, "scheduler");
    }
}
