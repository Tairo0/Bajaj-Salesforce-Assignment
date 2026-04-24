package com.srmquiz.domain;

public record SubmitResponse(
        boolean isCorrect,
        boolean isIdempotent,
        int submittedTotal,
        int expectedTotal,
        String message
) {
}

