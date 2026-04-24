package com.srmquiz.service;

import com.srmquiz.domain.DeduplicationKey;
import com.srmquiz.domain.ExecutionResult;
import com.srmquiz.domain.LeaderboardEntry;
import com.srmquiz.domain.LeaderboardResult;
import com.srmquiz.domain.PollResponse;
import com.srmquiz.domain.QuizEvent;
import com.srmquiz.domain.SubmitResponse;
import com.srmquiz.http.HttpQuizApiClient;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LeaderboardService {
    private final QuizApiClient client;
    private final Sleeper sleeper;

    public LeaderboardService(QuizApiClient client) {
        this(client, duration -> Thread.sleep(duration.toMillis()));
    }

    public LeaderboardService(QuizApiClient client, Sleeper sleeper) {
        this.client = client;
        this.sleeper = sleeper;
    }

    public ExecutionResult execute(String regNo, int pollCount, Duration delay, boolean submit)
            throws IOException, InterruptedException {
        List<QuizEvent> allEvents = new ArrayList<>();

        for (int poll = 0; poll < pollCount; poll++) {
            PollResponse response = client.fetchMessages(regNo, poll);
            validateResponse(regNo, poll, response);
            allEvents.addAll(response.events());
            System.out.printf("Poll %d completed. Received %d events.%n", poll, response.events().size());

            if (poll < pollCount - 1 && !delay.isZero() && !delay.isNegative()) {
                sleeper.sleep(delay);
            }
        }

        LeaderboardResult leaderboard = buildLeaderboard(allEvents);
        String payload = HttpQuizApiClient.buildSubmitPayload(regNo, leaderboard.entries());
        SubmitResponse submitResponse = null;

        if (submit) {
            submitResponse = client.submitLeaderboard(regNo, leaderboard.entries());
        }

        return new ExecutionResult(pollCount, leaderboard, payload, submitResponse);
    }

    public static LeaderboardResult buildLeaderboard(Collection<QuizEvent> events) {
        Set<DeduplicationKey> seen = new HashSet<>();
        Map<String, Integer> totalsByParticipant = new HashMap<>();
        int duplicateCount = 0;

        for (QuizEvent event : events) {
            if (seen.add(event.deduplicationKey())) {
                totalsByParticipant.merge(event.participant(), event.score(), Integer::sum);
            } else {
                duplicateCount++;
            }
        }

        List<LeaderboardEntry> entries = totalsByParticipant.entrySet().stream()
                .map(entry -> new LeaderboardEntry(entry.getKey(), entry.getValue()))
                .sorted(Comparator
                        .comparingInt(LeaderboardEntry::totalScore)
                        .reversed()
                        .thenComparing(LeaderboardEntry::participant, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(LeaderboardEntry::participant))
                .toList();

        int totalScore = entries.stream()
                .mapToInt(LeaderboardEntry::totalScore)
                .sum();

        return new LeaderboardResult(entries, totalScore, seen.size(), duplicateCount);
    }

    private static void validateResponse(String requestedRegNo, int requestedPoll, PollResponse response) {
        if (!requestedRegNo.equals(response.regNo())) {
            throw new IllegalStateException(
                    "Validator returned regNo " + response.regNo() + " for request " + requestedRegNo
            );
        }
        if (response.pollIndex() != requestedPoll) {
            throw new IllegalStateException(
                    "Validator returned pollIndex " + response.pollIndex() + " for request " + requestedPoll
            );
        }
    }
}
