package com.srmquiz.service;

import com.srmquiz.domain.LeaderboardEntry;
import com.srmquiz.domain.PollResponse;
import com.srmquiz.domain.SubmitResponse;

import java.io.IOException;
import java.util.List;

public interface QuizApiClient {
    PollResponse fetchMessages(String regNo, int pollIndex) throws IOException, InterruptedException;

    SubmitResponse submitLeaderboard(String regNo, List<LeaderboardEntry> leaderboard) throws IOException, InterruptedException;
}

