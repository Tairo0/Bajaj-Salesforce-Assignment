# Quiz Leaderboard System

Professional Java solution for the SRM quiz validator assignment. The application polls the validator API 10 times, waits 5 seconds between polls, removes duplicate quiz events using `roundId + participant`, builds the final leaderboard, computes the total score, and submits the leaderboard exactly once during a normal run.

## Problem Summary

The validator returns quiz score events across 10 poll calls:

- `GET /quiz/messages?regNo=<REG_NO>&poll=0` through `poll=9`
- Each response contains quiz events with `roundId`, `participant`, and `score`
- Some events can appear again in later polls
- A duplicate is defined by the same `roundId + participant`
- Only unique events should contribute to participant totals
- Final output must be sent to `POST /quiz/submit`

## Solution Approach

1. Poll the validator with poll values `0` to `9`.
2. Wait the required delay between poll calls.
3. Store every event received from all polls.
4. Create a deduplication key as `roundId + "::" + participant`.
5. Ignore repeated keys and keep the first occurrence.
6. Aggregate scores by participant.
7. Sort the leaderboard by `totalScore` descending, then participant name ascending for deterministic ties.
8. Submit the final leaderboard once.

This mirrors an enterprise integration pattern used in Salesforce and other CRM platforms: external callout, idempotent event handling, deterministic aggregation, and single final submission.

## Project Structure

```text
src/main/java/com/srmquiz/
  QuizLeaderboardApp.java          # CLI entry point
  config/AppConfig.java            # Argument and environment parsing
  domain/                          # Records for events, leaderboard, responses
  http/                            # HTTP API client and lightweight JSON utility
  service/                         # Polling, deduplication, aggregation workflow

src/test/java/com/srmquiz/
  LeaderboardServiceTest.java      # Dependency-free test runner
```

## Prerequisites

- Java 17 or newer
- No Maven, Gradle, or external libraries required

Verified locally with Java 21.

## Run Tests

From the repository root:

```bash
mkdir -p out/test
javac -d out/test $(find src/main/java src/test/java -name '*.java')
java -cp out/test com.srmquiz.LeaderboardServiceTest
```

Expected output:

```text
All tests passed.
```

## Build

```bash
mkdir -p out/main
javac -d out/main $(find src/main/java -name '*.java')
```

## Run Against Validator

Replace the registration number with your actual assigned registration number:

```bash
java -cp out/main com.srmquiz.QuizLeaderboardApp --regNo=2024CS101
```

You can also provide the registration number through an environment variable:

```bash
REG_NO=2024CS101 java -cp out/main com.srmquiz.QuizLeaderboardApp
```

The app uses this base URL by default:

```text
https://devapigw.vidalhealthtpa.com/srm-quiz-task
```

To override it:

```bash
java -cp out/main com.srmquiz.QuizLeaderboardApp \
  --regNo=2024CS101 \
  --baseUrl=https://devapigw.vidalhealthtpa.com/srm-quiz-task
```

## Dry Run

Use dry run while testing the aggregation logic. It performs the 10 polls and prints the payload that would be submitted, but it skips the final POST.

```bash
java -cp out/main com.srmquiz.QuizLeaderboardApp --regNo=2024CS101 --dryRun
```

For local debugging only, the delay can be reduced:

```bash
java -cp out/main com.srmquiz.QuizLeaderboardApp --regNo=2024CS101 --dryRun --delaySeconds=0
```

For final submission, do not use `--dryRun` and keep the required 5-second delay.

## Request Payload Sent

The final submission body follows the assignment format:

```json
{
  "regNo": "2024CS101",
  "leaderboard": [
    {
      "participant": "Alice",
      "totalScore": 100
    },
    {
      "participant": "Bob",
      "totalScore": 120
    }
  ]
}
```

## Key Design Decisions

- **Duplicate handling:** The first event for a `roundId + participant` pair is accepted; later appearances of the same pair are ignored.
- **Sorting:** The leaderboard is sorted by highest score first. Participant name is used as a stable tie-breaker.
- **Submit once:** A normal execution performs one submit call after all 10 polls are processed.
- **No dependencies:** The implementation uses only Java standard library APIs, which keeps the repository simple for evaluation.
- **Salesforce-style integration thinking:** The code treats remote API data as potentially duplicated and designs for idempotent processing, which is the same principle used when integrating Salesforce with external event or middleware systems.

## Error Handling

The application fails fast when:

- `regNo` is missing
- API status is not a 2xx response
- Required JSON fields are missing or malformed
- The response registration number does not match the requested registration number

Errors are printed to `stderr` and the process exits with a non-zero code.

## Submission Checklist

- Code is present in the repository
- README explains setup, execution, and design
- Tests pass with the provided commands
- Final run uses the real `regNo`
- Final run is executed once without `--dryRun`

