package com.srmquiz.domain;

import java.util.List;

public record PollResponse(
        String regNo,
        String setId,
        int pollIndex,
        List<QuizEvent> events
) {
    public PollResponse {
        if (regNo == null || regNo.isBlank()) {
            throw new IllegalArgumentException("regNo is required.");
        }
        regNo = regNo.trim();
        setId = setId == null ? "" : setId.trim();
        events = List.copyOf(events);
    }
}

