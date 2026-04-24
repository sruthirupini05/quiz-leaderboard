package com.quiz.api;

import com.quiz.model.Event;
import com.quiz.model.LeaderboardEntry;
import com.quiz.model.PollResponse;
import com.quiz.model.SubmitResponse;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class QuizApiClient {

    private static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    private static final String POLL_ENDPOINT = "/quiz/messages";
    private static final String SUBMIT_ENDPOINT = "/quiz/submit";

    private final String regNo;

    public QuizApiClient(String regNo) {
        this.regNo = regNo;
    }

    /**
     * Polls the quiz API for a given poll index (0–9)
     */
    public PollResponse poll(int pollIndex) throws Exception {
        String urlStr = BASE_URL + POLL_ENDPOINT + "?regNo=" + regNo + "&poll=" + pollIndex;
        System.out.println("[Poll " + pollIndex + "] GET " + urlStr);

        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Accept", "application/json");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);

        int responseCode = conn.getResponseCode();
        System.out.println("[Poll " + pollIndex + "] Response Code: " + responseCode);

        BufferedReader reader;
        if (responseCode >= 200 && responseCode < 300) {
            reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        } else {
            reader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
        }

        StringBuilder responseBody = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            responseBody.append(line);
        }
        reader.close();
        conn.disconnect();

        String body = responseBody.toString();
        System.out.println("[Poll " + pollIndex + "] Response Body: " + body);

        return parsePollResponse(body);
    }

    /**
     * Submits the final leaderboard
     */
    public SubmitResponse submit(List<LeaderboardEntry> leaderboard) throws Exception {
        String urlStr = BASE_URL + SUBMIT_ENDPOINT;
        System.out.println("\n[Submit] POST " + urlStr);

        // Build request JSON
        JSONObject requestJson = new JSONObject();
        requestJson.put("regNo", regNo);

        JSONArray leaderboardArray = new JSONArray();
        for (LeaderboardEntry entry : leaderboard) {
            JSONObject entryJson = new JSONObject();
            entryJson.put("participant", entry.getParticipant());
            entryJson.put("totalScore", entry.getTotalScore());
            leaderboardArray.put(entryJson);
        }
        requestJson.put("leaderboard", leaderboardArray);

        String requestBody = requestJson.toString();
        System.out.println("[Submit] Request Body: " + requestBody);

        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");
        conn.setDoOutput(true);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(requestBody.getBytes("UTF-8"));
        }

        int responseCode = conn.getResponseCode();
        System.out.println("[Submit] Response Code: " + responseCode);

        BufferedReader reader;
        if (responseCode >= 200 && responseCode < 300) {
            reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        } else {
            reader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
        }

        StringBuilder responseBody = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            responseBody.append(line);
        }
        reader.close();
        conn.disconnect();

        String body = responseBody.toString();
        System.out.println("[Submit] Response Body: " + body);

        return parseSubmitResponse(body);
    }

    // -------------------------------------------------------------------------
    // JSON Parsing (manual, no external library dependency beyond org.json)
    // -------------------------------------------------------------------------

    private PollResponse parsePollResponse(String json) {
        JSONObject obj = new JSONObject(json);
        PollResponse response = new PollResponse();
        response.setRegNo(obj.optString("regNo", ""));
        response.setSetId(obj.optString("setId", ""));
        response.setPollIndex(obj.optInt("pollIndex", -1));

        List<Event> events = new ArrayList<>();
        JSONArray eventsArray = obj.optJSONArray("events");
        if (eventsArray != null) {
            for (int i = 0; i < eventsArray.length(); i++) {
                JSONObject eventObj = eventsArray.getJSONObject(i);
                Event event = new Event();
                event.setRoundId(eventObj.optString("roundId", ""));
                event.setParticipant(eventObj.optString("participant", ""));
                event.setScore(eventObj.optInt("score", 0));
                events.add(event);
            }
        }
        response.setEvents(events);
        return response;
    }

    private SubmitResponse parseSubmitResponse(String json) {
        JSONObject obj = new JSONObject(json);
        SubmitResponse response = new SubmitResponse();
        response.setCorrect(obj.optBoolean("isCorrect", false));
        response.setIdempotent(obj.optBoolean("isIdempotent", false));
        response.setSubmittedTotal(obj.optInt("submittedTotal", 0));
        response.setExpectedTotal(obj.optInt("expectedTotal", 0));
        response.setMessage(obj.optString("message", ""));
        return response;
    }
}
