package com.uxplima.uxmessentials.vote.application.port;

import java.util.List;

public interface RewardDispatcher {

    void dispatch(List<String> commands, String playerName);
}
