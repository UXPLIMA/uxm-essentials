package com.uxplima.uxmessentials.teleport.application;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.domain.RequestDirection;
import com.uxplima.uxmessentials.teleport.domain.RequestId;

public sealed interface RemoteTeleport {

    String fromServer();

    record Request(
            String fromServer,
            RequestId id,
            PlayerRef requester,
            PlayerRef target,
            String targetServer,
            RequestDirection direction,
            int seeLevel,
            Duration ttl)
            implements RemoteTeleport {

        public Request {
            Objects.requireNonNull(fromServer, "fromServer");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(requester, "requester");
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(targetServer, "targetServer");
            Objects.requireNonNull(direction, "direction");
            Objects.requireNonNull(ttl, "ttl");
        }
    }

    record Answer(String fromServer, UUID id, Step step, String toServer, PlayerRef about, String detail)
            implements RemoteTeleport {

        public Answer {
            Objects.requireNonNull(fromServer, "fromServer");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(step, "step");
            Objects.requireNonNull(toServer, "toServer");
            Objects.requireNonNull(about, "about");
            Objects.requireNonNull(detail, "detail");
        }
    }

    record StaffMove(
            String fromServer,
            UUID id,
            PlayerRef actor,
            PlayerRef subject,
            PlayerRef destination,
            String subjectServer,
            int seeLevel)
            implements RemoteTeleport {

        public StaffMove {
            Objects.requireNonNull(fromServer, "fromServer");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(actor, "actor");
            Objects.requireNonNull(subject, "subject");
            Objects.requireNonNull(destination, "destination");
            Objects.requireNonNull(subjectServer, "subjectServer");
        }
    }

    enum Step {
        DELIVERED,
        OFFLINE,
        TOGGLED_OFF,
        BLOCKED,
        ACCEPTED,
        DENIED,
        EXPIRED,
        WITHDRAWN,
        MOVED,
        SENT,
        REFUSED,
        SUBJECT_OFFLINE,
        DESTINATION_OFFLINE,
        PROCEED
    }
}
