package com.srmquiz.domain;

import java.util.List;

public record LeaderboardResult(
        List<LeaderboardEntry> entries,
        int totalScore,
        int uniqueEventCount,
        int duplicateEventCount
) {
    public LeaderboardResult {
        entries = List.copyOf(entries);
    }
}

