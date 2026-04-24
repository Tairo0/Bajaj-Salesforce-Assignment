package com.srmquiz;

import com.srmquiz.domain.ExecutionResult;
import com.srmquiz.domain.LeaderboardEntry;
import com.srmquiz.domain.LeaderboardResult;
import com.srmquiz.domain.PollResponse;
import com.srmquiz.domain.QuizEvent;
import com.srmquiz.domain.SubmitResponse;
import com.srmquiz.service.LeaderboardService;
import com.srmquiz.service.QuizApiClient;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class LeaderboardServiceTest {
    private LeaderboardServiceTest() {
    }

    public static void main(String[] args) throws Exception {
        shouldDeduplicateAggregateAndSort();
        shouldPollTenTimesSleepBetweenPollsAndSubmitOnce();
        System.out.println("All tests passed.");
    }

    private static void shouldDeduplicateAggregateAndSort() {
        List<QuizEvent> events = List.of(
                new QuizEvent("R1", "Alice", 10),
                new QuizEvent("R1", "Alice", 10),
                new QuizEvent("R2", "Bob", 25),
                new QuizEvent("R2", "Alice", 30),
                new QuizEvent("R3", "Charlie", 25)
        );

        LeaderboardResult result = LeaderboardService.buildLeaderboard(events);

        assertEquals(4, result.uniqueEventCount(), "unique event count");
        assertEquals(1, result.duplicateEventCount(), "duplicate event count");
        assertEquals(90, result.totalScore(), "total score");
        assertEquals(List.of(
                new LeaderboardEntry("Alice", 40),
                new LeaderboardEntry("Bob", 25),
                new LeaderboardEntry("Charlie", 25)
        ), result.entries(), "leaderboard order");
    }

    private static void shouldPollTenTimesSleepBetweenPollsAndSubmitOnce() throws Exception {
        RecordingClient client = new RecordingClient();
        List<Duration> sleeps = new ArrayList<>();
        LeaderboardService service = new LeaderboardService(client, sleeps::add);

        ExecutionResult result = service.execute("2024CS101", 10, Duration.ofSeconds(5), true);

        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9), client.polls, "poll sequence");
        assertEquals(9, sleeps.size(), "sleep count");
        assertEquals(1, client.submitCount, "submit count");
        assertEquals(30, result.leaderboard().totalScore(), "service total score");
        assertEquals("{\"regNo\":\"2024CS101\",\"leaderboard\":[{\"participant\":\"Bob\",\"totalScore\":20},{\"participant\":\"Alice\",\"totalScore\":10}]}",
                result.submissionPayload(),
                "submission payload");
    }

    private static void assertEquals(Object expected, Object actual, String description) {
        if (!expected.equals(actual)) {
            throw new AssertionError(description + " expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static final class RecordingClient implements QuizApiClient {
        private final List<Integer> polls = new ArrayList<>();
        private int submitCount;

        @Override
        public PollResponse fetchMessages(String regNo, int pollIndex) throws IOException {
            polls.add(pollIndex);
            List<QuizEvent> events = switch (pollIndex) {
                case 0 -> List.of(
                        new QuizEvent("R1", "Alice", 10),
                        new QuizEvent("R1", "Bob", 20)
                );
                case 3 -> List.of(
                        new QuizEvent("R1", "Alice", 10)
                );
                default -> List.of();
            };
            return new PollResponse(regNo, "SET_1", pollIndex, events);
        }

        @Override
        public SubmitResponse submitLeaderboard(String regNo, List<LeaderboardEntry> leaderboard) {
            submitCount++;
            return new SubmitResponse(true, true, 30, 30, "Correct!");
        }
    }
}
