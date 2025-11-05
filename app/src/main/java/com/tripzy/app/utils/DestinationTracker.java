package com.tripzy.app.utils;

import android.content.Context;
import android.util.Log;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class DestinationTracker {
    private static final String TAG = "DestinationTracker";
    private FirebaseManager firebaseManager;

    public DestinationTracker(Context context) {
        firebaseManager = FirebaseManager.getInstance();
    }

    public void trackDestination(String destination) {
        firebaseManager.trackDestination(destination, new FirebaseManager.OnCompleteCallback() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Destination tracked: " + destination);
            }

            @Override
            public void onFailure(String error) {
                Log.e(TAG, "Failed to track destination: " + error);
            }
        });
    }

    // ✅ NEW: Decrement destination count
    public void decrementDestination(String destination) {
        firebaseManager.decrementDestination(destination, new FirebaseManager.OnCompleteCallback() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Destination count decremented: " + destination);
            }

            @Override
            public void onFailure(String error) {
                Log.e(TAG, "Failed to decrement destination: " + error);
            }
        });
    }

    public void getDestinations(DestinationsCallback callback) {
        firebaseManager.getDestinations(new FirebaseManager.DestinationsCallback() {
            @Override
            public void onSuccess(Map<String, Long> destinations) {
                callback.onSuccess(destinations);
            }

            @Override
            public void onFailure(String error) {
                callback.onFailure(error);
            }
        });
    }

    public void getTrendingDestinations(int limit, TrendingCallback callback) {
        firebaseManager.getDestinations(new FirebaseManager.DestinationsCallback() {
            @Override
            public void onSuccess(Map<String, Long> destinations) {
                List<Map.Entry<String, Long>> sorted = new ArrayList<>(destinations.entrySet());
                Collections.sort(sorted, new Comparator<Map.Entry<String, Long>>() {
                    @Override
                    public int compare(Map.Entry<String, Long> e1, Map.Entry<String, Long> e2) {
                        return e2.getValue().compareTo(e1.getValue());
                    }
                });

                List<Map.Entry<String, Long>> limited = sorted.subList(0, Math.min(limit, sorted.size()));
                callback.onSuccess(limited);
            }

            @Override
            public void onFailure(String error) {
                callback.onFailure(error);
            }
        });
    }

    public void clearDestinations() {
        firebaseManager.clearDestinations(new FirebaseManager.OnCompleteCallback() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Destinations cleared");
            }

            @Override
            public void onFailure(String error) {
                Log.e(TAG, "Failed to clear destinations: " + error);
            }
        });
    }

    public interface DestinationsCallback {
        void onSuccess(Map<String, Long> destinations);
        void onFailure(String error);
    }

    public interface TrendingCallback {
        void onSuccess(List<Map.Entry<String, Long>> trending);
        void onFailure(String error);
    }
}
