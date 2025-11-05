package com.tripzy.app.utils;

import android.content.Context;
import android.util.Log;
import com.google.firebase.auth.FirebaseAuth;
import com.google.gson.Gson;
import com.tripzy.app.models.ItineraryDay;
import com.tripzy.app.models.TripRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TripHistoryManager {
    private static final String TAG = "TripHistoryManager";
    private FirebaseManager firebaseManager;
    private Gson gson;

    public TripHistoryManager(Context context) {
        firebaseManager = FirebaseManager.getInstance();
        gson = new Gson();
    }

    public static class SavedTrip {
        public TripRequest request;
        public List<ItineraryDay> itinerary;
        public long timestamp;

        public SavedTrip(TripRequest request, List<ItineraryDay> itinerary) {
            this.request = request;
            this.itinerary = itinerary;
            this.timestamp = System.currentTimeMillis();
        }

        public SavedTrip(Map<String, Object> data) {
            this.timestamp = (long) data.get("timestamp");

            // Parse TripRequest
            Map<String, Object> reqData = (Map<String, Object>) data.get("request");
            this.request = new TripRequest(
                    (String) reqData.get("destination"),
                    ((Long) reqData.get("days")).intValue(),
                    (String) reqData.get("budget"),
                    (String) reqData.get("interests")
            );
            this.request.setTimestamp((long) reqData.get("timestamp"));

            // Parse Itinerary
            List<Map<String, Object>> itinData = (List<Map<String, Object>>) data.get("itinerary");
            this.itinerary = new ArrayList<>();
            Gson gson = new Gson();
            for (Map<String, Object> dayData : itinData) {
                String json = gson.toJson(dayData);
                ItineraryDay day = gson.fromJson(json, ItineraryDay.class);
                this.itinerary.add(day);
            }
        }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("timestamp", timestamp);

            // Convert TripRequest
            Map<String, Object> reqMap = new HashMap<>();
            reqMap.put("destination", request.getDestination());
            reqMap.put("days", request.getDays());
            reqMap.put("budget", request.getBudget());
            reqMap.put("interests", request.getInterests());
            reqMap.put("timestamp", request.getTimestamp());
            map.put("request", reqMap);

            // Convert Itinerary (Gson handles nested objects)
            Gson gson = new Gson();
            String itinJson = gson.toJson(itinerary);
            List<Map<String, Object>> itinList = gson.fromJson(itinJson, List.class);
            map.put("itinerary", itinList);

            return map;
        }
    }

    // ✅ FIXED: Add userId to trip data before saving
    public void saveTrip(TripRequest request, List<ItineraryDay> itinerary, FirebaseManager.OnCompleteCallback callback) {
        SavedTrip trip = new SavedTrip(request, itinerary);
        Map<String, Object> tripData = trip.toMap();

        // ✅ ADD THIS: Include userId so ProfileFragment can query by user
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            tripData.put("userId", FirebaseAuth.getInstance().getCurrentUser().getUid());
            Log.d(TAG, "Saving trip with userId: " + FirebaseAuth.getInstance().getCurrentUser().getUid());
        } else {
            Log.e(TAG, "WARNING: No user logged in, trip will not be counted in profile!");
        }

        firebaseManager.saveTripToHistory(tripData, callback);
    }

    public void getTripHistory(TripHistoryCallback callback) {
        firebaseManager.getTripHistory(new FirebaseManager.TripHistoryCallback() {
            @Override
            public void onSuccess(List<Map<String, Object>> trips) {
                List<SavedTrip> savedTrips = new ArrayList<>();
                for (Map<String, Object> tripData : trips) {
                    try {
                        SavedTrip trip = new SavedTrip(tripData);
                        savedTrips.add(trip);
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing trip: " + e.getMessage());
                    }
                }
                callback.onSuccess(savedTrips);
            }

            @Override
            public void onFailure(String error) {
                callback.onFailure(error);
            }
        });
    }

    // ✅ NEW: Delete trip method
    public void deleteTrip(long timestamp, FirebaseManager.OnCompleteCallback callback) {
        firebaseManager.deleteTripFromHistory(timestamp, callback);
    }

    public void clearHistory(FirebaseManager.OnCompleteCallback callback) {
        firebaseManager.clearTripHistory(callback);
    }

    public interface TripHistoryCallback {
        void onSuccess(List<SavedTrip> trips);
        void onFailure(String error);
    }
}
