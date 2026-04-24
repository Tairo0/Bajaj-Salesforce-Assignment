package com.srmquiz;

import com.srmquiz.config.AppConfig;
import com.srmquiz.domain.ExecutionResult;
import com.srmquiz.domain.LeaderboardEntry;
import com.srmquiz.http.HttpQuizApiClient;
import com.srmquiz.service.LeaderboardService;

public final class QuizLeaderboardApp {
    private QuizLeaderboardApp() {
    }

    public static void main(String[] args) {
        try {
            AppConfig config = AppConfig.from(args);
            if (config.helpRequested()) {
                System.out.println(AppConfig.usage());
                return;
            }

            LeaderboardService service = new LeaderboardService(new HttpQuizApiClient(config.baseUrl()));
            ExecutionResult result = service.execute(
                    config.regNo(),
                    AppConfig.REQUIRED_POLL_COUNT,
                    config.delay(),
                    !config.dryRun()
            );

            printResult(result, config.dryRun());
        } catch (Exception ex) {
            System.err.println("Execution failed: " + ex.getMessage());
            System.exit(1);
        }
    }

    private static void printResult(ExecutionResult result, boolean dryRun) {
        System.out.println();
        System.out.println("Leaderboard generated successfully");
        System.out.println("Polls executed       : " + result.pollsExecuted());
        System.out.println("Unique events        : " + result.leaderboard().uniqueEventCount());
        System.out.println("Duplicate events     : " + result.leaderboard().duplicateEventCount());
        System.out.println("Total score          : " + result.leaderboard().totalScore());
        System.out.println();
        System.out.println("Final leaderboard:");

        int rank = 1;
        for (LeaderboardEntry entry : result.leaderboard().entries()) {
            System.out.printf("%2d. %-30s %d%n", rank++, entry.participant(), entry.totalScore());
        }

        if (dryRun) {
            System.out.println();
            System.out.println("Dry run enabled. Submission was skipped.");
            System.out.println("Payload that would be submitted:");
            System.out.println(result.submissionPayload());
            return;
        }

        System.out.println();
        System.out.println("Submission response:");
        System.out.println("isCorrect      : " + result.submitResponse().isCorrect());
        System.out.println("isIdempotent   : " + result.submitResponse().isIdempotent());
        System.out.println("submittedTotal : " + result.submitResponse().submittedTotal());
        System.out.println("expectedTotal  : " + result.submitResponse().expectedTotal());
        System.out.println("message        : " + result.submitResponse().message());
    }
}

