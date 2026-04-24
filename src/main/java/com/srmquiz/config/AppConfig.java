package com.srmquiz.config;

import java.net.URI;
import java.time.Duration;

public record AppConfig(
        String regNo,
        URI baseUrl,
        Duration delay,
        boolean dryRun,
        boolean helpRequested
) {
    public static final int REQUIRED_POLL_COUNT = 10;
    private static final String DEFAULT_BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    private static final long DEFAULT_DELAY_SECONDS = 5;

    public static AppConfig from(String[] args) {
        String regNo = readEnv("REG_NO");
        String baseUrl = readEnv("QUIZ_BASE_URL");
        long delaySeconds = DEFAULT_DELAY_SECONDS;
        boolean dryRun = false;
        boolean help = false;

        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = DEFAULT_BASE_URL;
        }

        for (String arg : args) {
            if ("--help".equals(arg) || "-h".equals(arg)) {
                help = true;
            } else if ("--dryRun".equals(arg) || "--dry-run".equals(arg)) {
                dryRun = true;
            } else if (arg.startsWith("--regNo=")) {
                regNo = valueAfterEquals(arg, "--regNo");
            } else if (arg.startsWith("--baseUrl=")) {
                baseUrl = valueAfterEquals(arg, "--baseUrl");
            } else if (arg.startsWith("--delaySeconds=")) {
                delaySeconds = parseDelay(valueAfterEquals(arg, "--delaySeconds"));
            } else {
                throw new IllegalArgumentException("Unknown argument: " + arg);
            }
        }

        if (help) {
            return new AppConfig("", URI.create(DEFAULT_BASE_URL), Duration.ofSeconds(DEFAULT_DELAY_SECONDS), dryRun, true);
        }

        if (regNo == null || regNo.isBlank()) {
            throw new IllegalArgumentException("Missing registration number. Pass --regNo=<REG_NO> or set REG_NO.");
        }

        if (delaySeconds < 0) {
            throw new IllegalArgumentException("delaySeconds cannot be negative.");
        }

        return new AppConfig(regNo.trim(), URI.create(trimTrailingSlash(baseUrl)), Duration.ofSeconds(delaySeconds), dryRun, false);
    }

    public static String usage() {
        return """
                Usage:
                  java -cp out/main com.srmquiz.QuizLeaderboardApp --regNo=<REG_NO> [options]

                Options:
                  --regNo=<REG_NO>          Registration number used by the validator.
                  --baseUrl=<URL>           Validator base URL.
                  --delaySeconds=<SECONDS>  Delay between polls. Default: 5.
                  --dryRun                  Poll and aggregate, but skip POST /quiz/submit.
                  --help                    Show this help.
                """;
    }

    private static String valueAfterEquals(String arg, String name) {
        int equalsIndex = arg.indexOf('=');
        if (equalsIndex < 0 || equalsIndex == arg.length() - 1) {
            throw new IllegalArgumentException(name + " requires a value.");
        }
        return arg.substring(equalsIndex + 1).trim();
    }

    private static long parseDelay(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("delaySeconds must be a whole number.");
        }
    }

    private static String readEnv(String name) {
        return System.getenv(name);
    }

    private static String trimTrailingSlash(String value) {
        String trimmed = value.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}

