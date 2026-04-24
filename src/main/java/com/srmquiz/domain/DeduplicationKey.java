package com.srmquiz.domain;

public record DeduplicationKey(String roundId, String participant) {
    public DeduplicationKey {
        if (roundId == null || roundId.isBlank()) {
            throw new IllegalArgumentException("roundId is required.");
        }
        if (participant == null || participant.isBlank()) {
            throw new IllegalArgumentException("participant is required.");
        }
        roundId = roundId.trim();
        participant = participant.trim();
    }
}

