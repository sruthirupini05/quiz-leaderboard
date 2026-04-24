package com.quiz;

import com.quiz.api.QuizApiClient;
import com.quiz.model.Event;
import com.quiz.model.LeaderboardEntry;
import com.quiz.model.PollResponse;
import com.quiz.model.SubmitResponse;

import java.util.*;

public class QuizLeaderboardSystem {

    private static final int TOTAL_POLLS = 10;
    private static final long POLL_DELAY_MS = 5000; 

    private final String regNo;
    private final QuizApiClient apiClient;

    public QuizLeaderboardSystem(String regNo) {
        this.regNo = regNo;
        this.apiClient = new QuizApiClient(regNo);
    }

    public void run() {
        System.out.println("========================================");
        System.out.println("  Quiz Leaderboard System Starting");
        System.out.println("  Registration No: " + regNo);
        System.out.println("========================================\n");

        
        Map<String, Event> deduplicatedEvents = new LinkedHashMap<>();

        for (int poll = 0; poll < TOTAL_POLLS; poll++) {
            try {
                PollResponse response = apiClient.poll(poll);

                if (response.getEvents() != null) {
                    for (Event event : response.getEvents()) {
                        String dedupKey = event.getDeduplicationKey();

                        if (!deduplicatedEvents.containsKey(dedupKey)) {
                            deduplicatedEvents.put(dedupKey, event);
                            System.out.println("  ✓ Added: " + event);
                        } else {
                            System.out.println("  ⚠ Duplicate ignored: " + event);
                        }
                    }
                }

                if (poll < TOTAL_POLLS - 1) {
                    System.out.println("  [Waiting 5 seconds before next poll...]\n");
                    Thread.sleep(POLL_DELAY_MS);
                }

            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                System.err.println("Poll interrupted: " + ie.getMessage());
                break;
            } catch (Exception e) {
                System.err.println("Error during poll " + poll + ": " + e.getMessage());
                e.printStackTrace();
                // Continue with remaining polls even if one fails
            }
        }

        Map<String, Integer> scoreMap = new LinkedHashMap<>();
        for (Event event : deduplicatedEvents.values()) {
            scoreMap.merge(event.getParticipant(), event.getScore(), Integer::sum);
        }

        List<LeaderboardEntry> leaderboard = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : scoreMap.entrySet()) {
            leaderboard.add(new LeaderboardEntry(entry.getKey(), entry.getValue()));
        }
        Collections.sort(leaderboard);

        int totalScore = leaderboard.stream().mapToInt(LeaderboardEntry::getTotalScore).sum();

        System.out.println("\n========================================");
        System.out.println("  LEADERBOARD");
        System.out.println("========================================");
        int rank = 1;
        for (LeaderboardEntry entry : leaderboard) {
            System.out.printf("  #%d  %-20s %d pts%n", rank++, entry.getParticipant(), entry.getTotalScore());
        }
        System.out.println("----------------------------------------");
        System.out.println("  Total Score (all users): " + totalScore);
        System.out.println("========================================\n");

        try {
            System.out.println("Submitting leaderboard...");
            SubmitResponse submitResponse = apiClient.submit(leaderboard);

            System.out.println("\n========================================");
            System.out.println("  SUBMISSION RESULT");
            System.out.println("========================================");
            System.out.println("  Correct:          " + submitResponse.isCorrect());
            System.out.println("  Idempotent:       " + submitResponse.isIdempotent());
            System.out.println("  Submitted Total:  " + submitResponse.getSubmittedTotal());
            System.out.println("  Expected Total:   " + submitResponse.getExpectedTotal());
            System.out.println("  Message:          " + submitResponse.getMessage());
            System.out.println("========================================");

            if (submitResponse.isCorrect()) {
                System.out.println("\n✅ SUCCESS! Leaderboard is correct.");
            } else {
                System.out.println("\n❌ INCORRECT. Check your deduplication logic.");
            }

        } catch (Exception e) {
            System.err.println("Error during submission: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
