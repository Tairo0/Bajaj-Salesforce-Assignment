package com.srmquiz.domain;

public record ExecutionResult(
        int pollsExecuted,
        LeaderboardResult leaderboard,
        String submissionPayload,
        SubmitResponse submitResponse
) {
}

