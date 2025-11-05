package com.tripzy.app.tripplanner;

import android.util.Log;
import com.tripzy.app.models.ItineraryDay;
import com.tripzy.app.models.ItineraryItem;
import com.tripzy.app.models.TripRequest;
import com.tripzy.app.utils.Constants;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class GeminiAIPlanner {

    private static final String TAG = "GeminiAIPlanner";
    private OkHttpClient client;
    private int retryCount = 0; // ✅ NEW: Track retry attempts
    private static final int MAX_RETRIES = 3; // ✅ NEW: Max 3 retry attempts

    public interface TripPlannerCallback {
        void onSuccess(List<ItineraryDay> itinerary);
        void onError(String error);
    }

    public GeminiAIPlanner() {
        client = new OkHttpClient.Builder()
                .connectTimeout(120, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(120, TimeUnit.SECONDS)
                .build();
    }

    public void generateItinerary(TripRequest request, final TripPlannerCallback callback) {
        String prompt = buildTripPrompt(request);

        try {
            JSONObject requestJson = new JSONObject();
            JSONArray contentsArray = new JSONArray();
            JSONObject contentObject = new JSONObject();
            JSONArray partsArray = new JSONArray();
            JSONObject partObject = new JSONObject();

            partObject.put("text", prompt);
            partsArray.put(partObject);
            contentObject.put("parts", partsArray);
            contentsArray.put(contentObject);
            requestJson.put("contents", contentsArray);

            MediaType JSON = MediaType.get("application/json; charset=utf-8");
            RequestBody body = RequestBody.create(requestJson.toString(), JSON);

            String url = Constants.GEMINI_API_URL + "?key=" + Constants.GEMINI_API_KEY;
            Log.d(TAG, "API URL: " + url);

            Request httpRequest = new Request.Builder()
                    .url(url)
                    .post(body)
                    .addHeader("Content-Type", "application/json")
                    .build();

            client.newCall(httpRequest).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "API call failed", e);
                    callback.onError("Network error: Unable to connect to AI service");
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    try {
                        String responseBody = response.body().string();
                        Log.d(TAG, "API Response Code: " + response.code());
                        Log.d(TAG, "API Response: " + responseBody);

                        if (response.isSuccessful()) {
                            retryCount = 0; // ✅ Reset retry count on success
                            String aiText = parseGeminiResponse(responseBody);
                            List<ItineraryDay> itinerary = parseItineraryFromText(aiText, request.getDays());
                            callback.onSuccess(itinerary);
                        } else if (response.code() == 503) {
                            // ✅ NEW: Automatic retry on 503 error
                            if (retryCount < MAX_RETRIES) {
                                retryCount++;
                                int waitTime = retryCount * 2; // Progressive backoff: 2s, 4s, 6s
                                Log.w(TAG, "503 error - Model overloaded. Retry " + retryCount + "/" + MAX_RETRIES + " in " + waitTime + " seconds...");

                                // Wait and retry
                                new Thread(() -> {
                                    try {
                                        Thread.sleep(waitTime * 1000);
                                        generateItinerary(request, callback);
                                    } catch (InterruptedException e) {
                                        callback.onError("AI service temporarily unavailable. Please try again later.");
                                    }
                                }).start();
                            } else {
                                retryCount = 0; // Reset for next request
                                callback.onError("AI service is busy right now. Please try again in a few minutes.");
                            }
                        } else {
                            Log.e(TAG, "API error: " + responseBody);
                            callback.onError("AI service error: " + response.code());
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Parsing error", e);
                        callback.onError("Error processing AI response");
                    }
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Request creation error", e);
            callback.onError("Error creating request");
        }
    }

    private String buildTripPrompt(TripRequest request) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Create a detailed ").append(request.getDays()).append("-day travel itinerary for ")
                .append(request.getDestination()).append(".\n\n");

        if (request.getBudget() != null && !request.getBudget().isEmpty()) {
            prompt.append("Budget: ").append(request.getBudget()).append(" in Indian Rupees (INR)\n");
        }

        if (request.getInterests() != null && !request.getInterests().isEmpty()) {
            prompt.append("Interests: ").append(request.getInterests()).append("\n");
        }

        prompt.append("\nIMPORTANT: Please format the itinerary EXACTLY as follows:\n\n");
        prompt.append("DAY 1: [Title of the day's theme]\n");
        prompt.append("- 9:00 AM - [Activity Name]: [Brief description] (Duration: 2 hours, Cost: ₹500)\n");
        prompt.append("- 12:00 PM - [Activity Name]: [Brief description] (Duration: 1 hour, Cost: ₹300)\n");
        prompt.append("- 2:00 PM - [Activity Name]: [Brief description] (Duration: 3 hours, Cost: ₹800)\n\n");
        prompt.append("DAY 2: [Title of the day's theme]\n");
        prompt.append("- [Continue same format]\n\n");

        prompt.append("REQUIREMENTS:\n");
        prompt.append("1. Each day must have 4-6 activities with specific times (use AM/PM format)\n");
        prompt.append("2. Include realistic costs in Indian Rupees (₹) for each activity\n");
        prompt.append("3. Cost estimates should include:\n");
        prompt.append("   - Entry fees: ₹200-₹1000 for monuments/museums\n");
        prompt.append("   - Meals: ₹300-₹800 for lunch/dinner at decent restaurants\n");
        prompt.append("   - Activities/Tours: ₹500-₹2000 depending on type\n");
        prompt.append("   - Shopping/Markets: ₹200-₹1000\n");
        prompt.append("4. Duration should be in hours (e.g., '2 hours', '1.5 hours')\n");
        prompt.append("5. Include varied activities: sightseeing, meals, shopping, cultural experiences\n");
        prompt.append("6. DO NOT include summary sections or total cost breakdowns within the day content\n");
        prompt.append("7. Make costs realistic for ").append(request.getDestination()).append("\n");

        return prompt.toString();
    }

    private String parseGeminiResponse(String responseBody) throws Exception {
        JSONObject jsonResponse = new JSONObject(responseBody);
        JSONArray candidates = jsonResponse.getJSONArray("candidates");

        if (candidates.length() > 0) {
            JSONObject firstCandidate = candidates.getJSONObject(0);
            JSONObject content = firstCandidate.getJSONObject("content");
            JSONArray parts = content.getJSONArray("parts");

            if (parts.length() > 0) {
                return parts.getJSONObject(0).getString("text");
            }
        }

        throw new Exception("No response from AI");
    }

    private List<ItineraryDay> parseItineraryFromText(String aiText, int expectedDays) {
        List<ItineraryDay> days = new ArrayList<>();

        try {
            String[] dayBlocks = aiText.split("(?i)(?:\\*\\*)?\\s*DAY\\s+\\d+\\s*:?\\s*(?:\\*\\*)?");

            Log.d(TAG, "Total day blocks found: " + dayBlocks.length + " (expected " + expectedDays + " days)");

            for (int i = 1; i < dayBlocks.length && days.size() < expectedDays; i++) {
                String dayText = dayBlocks[i];

                if (dayText.trim().isEmpty()) {
                    continue;
                }

                dayText = cleanDayText(dayText);

                ItineraryDay day = new ItineraryDay();
                day.setDayNumber(days.size() + 1);

                String[] lines = dayText.trim().split("\n");
                if (lines.length > 0) {
                    String titleLine = lines[0].trim();
                    titleLine = titleLine.replaceAll("\\*\\*", "").replaceAll("##", "").trim();
                    day.setTitle("Day " + day.getDayNumber() + ": " + titleLine);
                } else {
                    day.setTitle("Day " + day.getDayNumber());
                }

                List<ItineraryItem> items = parseActivities(dayText);
                day.setItems(items);

                double totalCost = 0;
                for (ItineraryItem item : items) {
                    totalCost += item.getEstimatedCost();
                }
                day.setTotalCost(totalCost);

                days.add(day);
                Log.d(TAG, "Parsed Day " + day.getDayNumber() + ": " + day.getTitle() + " (" + items.size() + " activities, ₹" + totalCost + ")");
            }

            if (days.isEmpty()) {
                Log.w(TAG, "No days parsed, using fallback");
                days = createFallbackItinerary(aiText, expectedDays);
            }

        } catch (Exception e) {
            Log.e(TAG, "Error parsing itinerary", e);
            days = createFallbackItinerary(aiText, expectedDays);
        }

        return days;
    }

    private String cleanDayText(String dayText) {
        StringBuilder cleaned = new StringBuilder();
        String[] lines = dayText.split("\n");

        for (String line : lines) {
            String trimmedLine = line.trim().toLowerCase();

            if (trimmedLine.startsWith("estimated total") ||
                    trimmedLine.startsWith("total cost") ||
                    trimmedLine.startsWith("transport:") ||
                    trimmedLine.startsWith("food:") ||
                    trimmedLine.startsWith("activities:") ||
                    trimmedLine.contains("inr ") && trimmedLine.contains("|") ||
                    trimmedLine.matches(".*:\\s*inr\\s*\\d+.*")) {
                continue;
            }

            cleaned.append(line).append("\n");
        }

        return cleaned.toString();
    }

    private List<ItineraryItem> parseActivities(String dayText) {
        List<ItineraryItem> items = new ArrayList<>();

        Pattern pattern = Pattern.compile("[-•]\\s*(\\d{1,2}:\\d{2}\\s*[AP]M)?\\s*-?\\s*([^:]+):\\s*([^\\(\\n]+)(?:\\(([^\\)]*)\\))?");
        Matcher matcher = pattern.matcher(dayText);

        while (matcher.find()) {
            ItineraryItem item = new ItineraryItem();

            String time = matcher.group(1);
            item.setTime(time != null ? time.trim() : "TBD");

            String name = matcher.group(2);
            item.setName(name != null ? name.trim() : "Activity");

            String description = matcher.group(3);
            item.setDescription(description != null ? description.trim() : "");

            String details = matcher.group(4);
            if (details != null) {
                extractDurationAndCost(details, item);
            } else {
                item.setDuration("2 hours");
                item.setEstimatedCost(500.0);
            }

            items.add(item);
            Log.d(TAG, "Parsed activity: " + item.getName() + " - ₹" + item.getEstimatedCost());
        }

        return items;
    }

    private void extractDurationAndCost(String details, ItineraryItem item) {
        Pattern durationPattern = Pattern.compile("(\\d+\\.?\\d*)\\s*(hour|hr|h)", Pattern.CASE_INSENSITIVE);
        Matcher durationMatcher = durationPattern.matcher(details);
        if (durationMatcher.find()) {
            String hours = durationMatcher.group(1);
            item.setDuration(hours + " hours");
        } else {
            item.setDuration("2 hours");
        }

        Pattern costPattern = Pattern.compile("[₹$]\\s*(\\d+(?:,\\d{3})*)|(?:INR|Rs\\.?)\\s*(\\d+(?:,\\d{3})*)");
        Matcher costMatcher = costPattern.matcher(details);
        if (costMatcher.find()) {
            String costStr = costMatcher.group(1) != null ? costMatcher.group(1) : costMatcher.group(2);
            costStr = costStr.replaceAll(",", "");
            item.setEstimatedCost(Double.parseDouble(costStr));
        } else {
            item.setEstimatedCost(500.0);
        }
    }

    private List<ItineraryDay> createFallbackItinerary(String aiText, int days) {
        List<ItineraryDay> itinerary = new ArrayList<>();

        for (int i = 1; i <= days; i++) {
            ItineraryDay day = new ItineraryDay();
            day.setDayNumber(i);
            day.setTitle("Day " + i);

            List<ItineraryItem> items = new ArrayList<>();
            ItineraryItem item = new ItineraryItem();
            item.setName("AI Generated Itinerary");
            item.setDescription(aiText.length() > 200 ? aiText.substring(0, 200) + "..." : aiText);
            item.setTime("All Day");
            item.setDuration("Full day");
            item.setEstimatedCost(500.0);
            items.add(item);

            day.setItems(items);
            day.setTotalCost(500.0);
            itinerary.add(day);
        }

        return itinerary;
    }
}
