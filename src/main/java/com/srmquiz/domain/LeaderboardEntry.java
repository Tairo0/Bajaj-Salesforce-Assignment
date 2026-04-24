package com.srmquiz.domain;

public record LeaderboardEntry(String participant, int totalScore) {
    public LeaderboardEntry {
        if (participant == null || participant.isBlank()) {
            throw new IllegalArgumentException("participant is required.");
        }
        participant = participant.trim();
    }
}

