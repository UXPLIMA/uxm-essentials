package com.uxplima.uxmessentials.vote.adapter;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.vote.adapter.inbound.gui.VoteSitesMenu;
import com.uxplima.uxmessentials.vote.application.AddPartyCount;
import com.uxplima.uxmessentials.vote.application.ApplyQueuedRewards;
import com.uxplima.uxmessentials.vote.application.ForceParty;
import com.uxplima.uxmessentials.vote.application.GiveVote;
import com.uxplima.uxmessentials.vote.application.HandleVote;
import com.uxplima.uxmessentials.vote.application.ResetVoterTotals;
import com.uxplima.uxmessentials.vote.application.SetPartyCount;
import com.uxplima.uxmessentials.vote.application.ShowLastVote;
import com.uxplima.uxmessentials.vote.application.ShowNextVote;
import com.uxplima.uxmessentials.vote.application.ShowVoteStreak;
import com.uxplima.uxmessentials.vote.application.ShowVoteTotals;
import com.uxplima.uxmessentials.vote.application.TopVoters;
import com.uxplima.uxmessentials.vote.application.VoteLinks;
import com.uxplima.uxmessentials.vote.application.VotePartyStatus;
import com.uxplima.uxmessentials.vote.application.VoteReminderEligibility;
import com.uxplima.uxmessentials.vote.application.port.BroadcastVisibility;
import com.uxplima.uxmessentials.vote.application.port.ReminderPreferences;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record VoteServices(
        HandleVote handleVote,
        ApplyQueuedRewards applyQueuedRewards,
        VoteLinks voteLinks,
        VoteSitesMenu voteSitesGui,
        VotePartyStatus votePartyStatus,
        ShowVoteTotals showVoteTotals,
        ShowVoteStreak showVoteStreak,
        TopVoters topVoters,
        ShowNextVote showNextVote,
        ShowLastVote showLastVote,
        VoteReminderEligibility reminderEligibility,
        ReminderPreferences reminderPreferences,
        BroadcastVisibility broadcastVisibility,
        ForceParty forceParty,
        SetPartyCount setPartyCount,
        AddPartyCount addPartyCount,
        GiveVote giveVote,
        ResetVoterTotals resetVoterTotals,
        PlayerLookup playerLookup,
        Scheduler scheduler,
        Messages messages) {

    public VoteServices {
        Objects.requireNonNull(handleVote, "handleVote");
        Objects.requireNonNull(applyQueuedRewards, "applyQueuedRewards");
        Objects.requireNonNull(voteLinks, "voteLinks");
        Objects.requireNonNull(voteSitesGui, "voteSitesGui");
        Objects.requireNonNull(votePartyStatus, "votePartyStatus");
        Objects.requireNonNull(showVoteTotals, "showVoteTotals");
        Objects.requireNonNull(showVoteStreak, "showVoteStreak");
        Objects.requireNonNull(topVoters, "topVoters");
        Objects.requireNonNull(showNextVote, "showNextVote");
        Objects.requireNonNull(showLastVote, "showLastVote");
        Objects.requireNonNull(reminderEligibility, "reminderEligibility");
        Objects.requireNonNull(reminderPreferences, "reminderPreferences");
        Objects.requireNonNull(broadcastVisibility, "broadcastVisibility");
        Objects.requireNonNull(forceParty, "forceParty");
        Objects.requireNonNull(setPartyCount, "setPartyCount");
        Objects.requireNonNull(addPartyCount, "addPartyCount");
        Objects.requireNonNull(giveVote, "giveVote");
        Objects.requireNonNull(resetVoterTotals, "resetVoterTotals");
        Objects.requireNonNull(playerLookup, "playerLookup");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(messages, "messages");
    }
}
