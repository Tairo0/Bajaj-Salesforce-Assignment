package com.srmquiz.domain;

public record QuizEvent(String roundId, String participant, int score) {
    public QuizEvent {
        if (roundId == null || roundId.isBlank()) {
            throw new IllegalArgumentException("roundId is required.");
        }
        if (participant == null || participant.isBlank()) {
            throw new IllegalArgumentException("participant is required.");
        }
        roundId = roundId.trim();
        participant = participant.trim();
    }

    public DeduplicationKey deduplicationKey() {
        return new DeduplicationKey(roundId, participant);
    }
}

