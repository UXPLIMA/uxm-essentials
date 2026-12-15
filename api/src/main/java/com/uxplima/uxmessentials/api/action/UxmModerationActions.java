package com.uxplima.uxmessentials.api.action;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmSanction;
import com.uxplima.uxmessentials.api.view.UxmWarn;

public interface UxmModerationActions {

    UxmModerationActions silently();

    CompletableFuture<UxmResult<UxmSanction>> ban(UUID targetId, String reason);

    CompletableFuture<UxmResult<UxmSanction>> ban(UUID targetId);

    CompletableFuture<UxmResult<UxmSanction>> tempBan(UUID targetId, Duration duration, String reason);

    CompletableFuture<UxmResult<UxmSanction>> tempBan(UUID targetId, Duration duration);

    CompletableFuture<UxmOutcome> unban(UUID targetId);

    CompletableFuture<UxmResult<UxmSanction>> mute(UUID targetId, String reason);

    CompletableFuture<UxmResult<UxmSanction>> mute(UUID targetId);

    CompletableFuture<UxmResult<UxmSanction>> tempMute(UUID targetId, Duration duration, String reason);

    CompletableFuture<UxmResult<UxmSanction>> tempMute(UUID targetId, Duration duration);

    CompletableFuture<UxmOutcome> unmute(UUID targetId);

    CompletableFuture<UxmOutcome> kick(UUID targetId, String reason);

    CompletableFuture<UxmOutcome> kick(UUID targetId);

    CompletableFuture<UxmResult<UxmWarn>> warn(UUID targetId, String reason);

    CompletableFuture<UxmResult<UxmSanction>> jail(UUID targetId, String jail, String reason);

    CompletableFuture<UxmResult<UxmSanction>> jail(UUID targetId, String jail, Duration duration, String reason);

    CompletableFuture<UxmOutcome> unjail(UUID targetId);
}
