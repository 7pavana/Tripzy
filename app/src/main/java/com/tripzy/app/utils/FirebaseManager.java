package com.tripzy.app.utils;

import android.net.Uri;
import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import com.tripzy.app.models.Place;
import com.tripzy.app.models.UserProfile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirebaseManager {
    private static final String TAG = "FirebaseManager";
    private static FirebaseManager instance;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private FirebaseUser currentUser;

    private FirebaseManager() {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        currentUser = mAuth.getCurrentUser();
    }

    public static synchronized FirebaseManager getInstance() {
        if (instance == null) {
            instance = new FirebaseManager();
        }
        return instance;
    }

    public FirebaseUser getCurrentUser() {
        return mAuth.getCurrentUser();
    }

    public String getCurrentUserId() {
        FirebaseUser user = getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    // ==================== USER PROFILE OPERATIONS ====================

    public interface UserProfileCallback {
        void onSuccess(UserProfile profile);
        void onFailure(String error);
    }

    public interface ProfileExistsCallback {
        void onResult(boolean exists);
    }

    public void createUserProfile(String name, OnCompleteCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        FirebaseUser firebaseUser = getCurrentUser();
        Map<String, Object> userProfile = new HashMap<>();
        userProfile.put("userId", userId);
        userProfile.put("name", name);
        userProfile.put("email", firebaseUser.getEmail());
        userProfile.put("profilePicture", "");
        userProfile.put("createdAt", System.currentTimeMillis());
        userProfile.put("lastLogin", System.currentTimeMillis());
        userProfile.put("lastSearchedLocation", "");

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .set(userProfile)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User profile created successfully");
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating user profile", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void getUserProfile(UserProfileCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        UserProfile profile = documentSnapshot.toObject(UserProfile.class);
                        callback.onSuccess(profile);
                    } else {
                        callback.onFailure("Profile not found");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting user profile", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void checkUserProfileExists(ProfileExistsCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onResult(false);
            return;
        }

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    callback.onResult(documentSnapshot.exists());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking profile existence", e);
                    callback.onResult(false);
                });
    }

    public void updateUserProfile(Map<String, Object> updates, OnCompleteCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Profile updated successfully");
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating profile", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void updateLastLogin() {
        String userId = getCurrentUserId();
        if (userId != null) {
            Map<String, Object> update = new HashMap<>();
            update.put("lastLogin", System.currentTimeMillis());
            db.collection(Constants.COLLECTION_USERS)
                    .document(userId)
                    .set(update, SetOptions.merge());
        }
    }

    public void updateLastSearchedLocation(String location) {
        String userId = getCurrentUserId();
        if (userId != null) {
            Map<String, Object> update = new HashMap<>();
            update.put("lastSearchedLocation", location);
            db.collection(Constants.COLLECTION_USERS)
                    .document(userId)
                    .update(update);
        }
    }

    // ==================== PROFILE PICTURE OPERATIONS ====================

    public interface UploadCallback {
        void onProgress(int progress);
        void onSuccess(String downloadUrl);
        void onFailure(String error);
    }

    public void uploadProfilePicture(Uri imageUri, UploadCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        StorageReference profilePicRef = storage.getReference()
                .child("profile_pictures")
                .child(userId + ".jpg");

        UploadTask uploadTask = profilePicRef.putFile(imageUri);

        uploadTask.addOnProgressListener(taskSnapshot -> {
            double progress = (100.0 * taskSnapshot.getBytesTransferred()) / taskSnapshot.getTotalByteCount();
            callback.onProgress((int) progress);
        }).addOnSuccessListener(taskSnapshot -> {
            profilePicRef.getDownloadUrl().addOnSuccessListener(uri -> {
                String downloadUrl = uri.toString();

                Map<String, Object> update = new HashMap<>();
                update.put("profilePicture", downloadUrl);
                updateUserProfile(update, new OnCompleteCallback() {
                    @Override
                    public void onSuccess() {
                        callback.onSuccess(downloadUrl);
                    }

                    @Override
                    public void onFailure(String error) {
                        callback.onFailure(error);
                    }
                });
            });
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Error uploading profile picture", e);
            callback.onFailure(e.getMessage());
        });
    }

    // ==================== FAVORITES OPERATIONS ====================

    public interface FavoritesCallback {
        void onSuccess(List<Place> favorites);
        void onFailure(String error);
    }

    public void saveFavorite(Place place, OnCompleteCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            Log.e(TAG, "saveFavorite: User not authenticated");
            callback.onFailure("User not authenticated");
            return;
        }

        String placeId = place.getPlaceId();
        if (placeId == null || placeId.isEmpty()) {
            Log.e(TAG, "saveFavorite: PlaceId is null or empty!");
            callback.onFailure("Invalid place ID");
            return;
        }

        Log.d(TAG, "Saving favorite - UserId: " + userId + ", PlaceId: " + placeId);

        Map<String, Object> favoriteData = new HashMap<>();
        favoriteData.put("placeId", placeId);
        favoriteData.put("name", place.getName());
        favoriteData.put("address", place.getAddress());
        favoriteData.put("category", place.getCategory());
        favoriteData.put("rating", place.getRating());
        favoriteData.put("photoUrl", place.getPhotoUrl());
        favoriteData.put("latitude", place.getLatitude());
        favoriteData.put("longitude", place.getLongitude());
        favoriteData.put("savedAt", System.currentTimeMillis());

        db.collection(Constants.COLLECTION_FAVORITES)
                .document(userId)
                .collection("places")
                .document(placeId)
                .set(favoriteData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Favorite saved successfully to Firebase!");
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error saving favorite: " + e.getMessage(), e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void removeFavorite(String placeId, OnCompleteCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        db.collection(Constants.COLLECTION_FAVORITES)
                .document(userId)
                .collection("places")
                .document(placeId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Favorite removed successfully");
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error removing favorite", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void getAllFavorites(FavoritesCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        db.collection(Constants.COLLECTION_FAVORITES)
                .document(userId)
                .collection("places")
                .orderBy("savedAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Place> favorites = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        Place place = new Place(
                                doc.getString("placeId"),
                                doc.getString("name"),
                                doc.getString("address"),
                                doc.getString("category"),
                                doc.getDouble("rating") != null ? doc.getDouble("rating") : 0.0,
                                doc.getString("photoUrl"),
                                doc.getDouble("latitude") != null ? doc.getDouble("latitude") : 0.0,
                                doc.getDouble("longitude") != null ? doc.getDouble("longitude") : 0.0
                        );
                        favorites.add(place);
                    }
                    callback.onSuccess(favorites);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting favorites", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void getFavoritesCount(CountCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onCount(0);
            return;
        }

        db.collection(Constants.COLLECTION_FAVORITES)
                .document(userId)
                .collection("places")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    callback.onCount(queryDocumentSnapshots.size());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting favorites count", e);
                    callback.onCount(0);
                });
    }

    public void isFavorite(String placeId, FavoriteCheckCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onResult(false);
            return;
        }

        db.collection(Constants.COLLECTION_FAVORITES)
                .document(userId)
                .collection("places")
                .document(placeId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    callback.onResult(documentSnapshot.exists());
                })
                .addOnFailureListener(e -> {
                    callback.onResult(false);
                });
    }

    // ==================== TRIP OPERATIONS ====================

    public interface TripsCallback {
        void onSuccess(List<Map<String, Object>> trips);
        void onFailure(String error);
    }

    public void saveTrip(Map<String, Object> tripData, OnCompleteCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        tripData.put("userId", userId);
        tripData.put("createdAt", com.google.firebase.Timestamp.now());

        db.collection(Constants.COLLECTION_TRIPS)
                .add(tripData)
                .addOnSuccessListener(documentReference -> {
                    Log.d(TAG, "✅ Trip saved successfully with ID: " + documentReference.getId());
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error saving trip", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void getAllTrips(TripsCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        db.collection(Constants.COLLECTION_TRIPS)
                .whereEqualTo("userId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Map<String, Object>> trips = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        Map<String, Object> trip = doc.getData();
                        if (trip != null) {
                            trip.put("tripId", doc.getId());
                            trips.add(trip);
                        }
                    }
                    Log.d(TAG, "✅ Retrieved " + trips.size() + " trips");
                    callback.onSuccess(trips);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error getting trips", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void getTripsCount(CountCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onCount(0);
            return;
        }

        db.collection(Constants.COLLECTION_TRIPS)
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int count = queryDocumentSnapshots.size();
                    Log.d(TAG, "✅ Trips count: " + count);
                    callback.onCount(count);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error getting trips count", e);
                    callback.onCount(0);
                });
    }

    // ==================== TRIP HISTORY OPERATIONS ====================

    public interface TripHistoryCallback {
        void onSuccess(List<Map<String, Object>> tripHistory);
        void onFailure(String error);
    }

    public interface SingleTripCallback {
        void onSuccess(Map<String, Object> trip);
        void onFailure(String error);
    }

    // ✅ FIXED: Save to BOTH main trips collection AND user history
    public void saveTripToHistory(Map<String, Object> tripData, OnCompleteCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        tripData.put("userId", userId);
        tripData.put("timestamp", System.currentTimeMillis());

        // ✅ FIXED: Save to BOTH locations
        // 1. Save to main "trips" collection (for ProfileFragment count)
        db.collection("trips")
                .add(tripData)
                .addOnSuccessListener(mainTripRef -> {
                    Log.d(TAG, "✅ Trip saved to main trips collection: " + mainTripRef.getId());

                    // 2. Also save to user's history subcollection (for TripFragment recent trips)
                    db.collection(Constants.COLLECTION_USERS)
                            .document(userId)
                            .collection(Constants.COLLECTION_TRIP_HISTORY)
                            .add(tripData)
                            .addOnSuccessListener(historyRef -> {
                                Log.d(TAG, "✅ Trip saved to history: " + historyRef.getId());
                                limitTripHistory();
                                callback.onSuccess();
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "⚠️ Error saving to history (but main trips saved): " + e.getMessage());
                                // Still call success since main collection saved
                                callback.onSuccess();
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error saving trip to main collection", e);
                    callback.onFailure(e.getMessage());
                });
    }

    private void limitTripHistory() {
        String userId = getCurrentUserId();
        if (userId == null) return;

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .collection(Constants.COLLECTION_TRIP_HISTORY)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<DocumentSnapshot> docs = queryDocumentSnapshots.getDocuments();
                    if (docs.size() > 3) {
                        for (int i = 3; i < docs.size(); i++) {
                            docs.get(i).getReference().delete();
                        }
                        Log.d(TAG, "✅ Cleaned old trip history, kept last 3");
                    }
                });
    }

    public void getTripHistory(TripHistoryCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .collection(Constants.COLLECTION_TRIP_HISTORY)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(3)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Map<String, Object>> trips = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        Map<String, Object> trip = doc.getData();
                        if (trip != null) {
                            trip.put("tripId", doc.getId());
                            trips.add(trip);
                        }
                    }
                    Log.d(TAG, "✅ Retrieved " + trips.size() + " trips from history");
                    callback.onSuccess(trips);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error getting trip history", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void deleteTripFromHistory(long timestamp, OnCompleteCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .collection(Constants.COLLECTION_TRIP_HISTORY)
                .whereEqualTo("timestamp", timestamp)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        queryDocumentSnapshots.getDocuments().get(0).getReference().delete()
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "✅ Trip deleted from history");
                                    callback.onSuccess();
                                })
                                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
                    } else {
                        callback.onFailure("Trip not found");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void clearTripHistory(OnCompleteCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .collection(Constants.COLLECTION_TRIP_HISTORY)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        doc.getReference().delete();
                    }
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // ==================== DESTINATION TRACKING OPERATIONS ====================

    public interface DestinationsCallback {
        void onSuccess(Map<String, Long> destinations);
        void onFailure(String error);
    }

    public void trackDestination(String destination, OnCompleteCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        String destId = destination.toLowerCase().replace(" ", "_");

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .collection(Constants.COLLECTION_DESTINATIONS)
                .document(destId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    long currentCount = 0;
                    if (documentSnapshot.exists()) {
                        Long count = documentSnapshot.getLong("count");
                        currentCount = (count != null) ? count : 0;
                    }

                    Map<String, Object> data = new HashMap<>();
                    data.put("destination", destination);
                    data.put("count", currentCount + 1);
                    data.put("lastSearched", System.currentTimeMillis());

                    db.collection(Constants.COLLECTION_USERS)
                            .document(userId)
                            .collection(Constants.COLLECTION_DESTINATIONS)
                            .document(destId)
                            .set(data)
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "✅ Destination tracked: " + destination);
                                callback.onSuccess();
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "❌ Error tracking destination", e);
                                callback.onFailure(e.getMessage());
                            });
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void getDestinations(DestinationsCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .collection(Constants.COLLECTION_DESTINATIONS)
                .orderBy("count", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Map<String, Long> destinations = new HashMap<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        String dest = doc.getString("destination");
                        Long count = doc.getLong("count");
                        if (dest != null && count != null) {
                            destinations.put(dest, count);
                        }
                    }
                    Log.d(TAG, "✅ Retrieved " + destinations.size() + " destinations");
                    callback.onSuccess(destinations);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error getting destinations", e);
                    callback.onFailure(e.getMessage());
                });
    }

    // ✅ NEW: Decrement destination count
    public void decrementDestination(String destination, OnCompleteCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        String destId = destination.toLowerCase().replace(" ", "_");

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .collection(Constants.COLLECTION_DESTINATIONS)
                .document(destId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Long count = documentSnapshot.getLong("count");
                        long currentCount = (count != null) ? count : 0;

                        if (currentCount <= 1) {
                            // Delete the destination if count becomes 0
                            documentSnapshot.getReference().delete()
                                    .addOnSuccessListener(aVoid -> {
                                        Log.d(TAG, "✅ Destination removed: " + destination);
                                        callback.onSuccess();
                                    })
                                    .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
                        } else {
                            // Decrement count
                            Map<String, Object> data = new HashMap<>();
                            data.put("destination", destination);
                            data.put("count", currentCount - 1);
                            data.put("lastSearched", System.currentTimeMillis());

                            documentSnapshot.getReference().set(data)
                                    .addOnSuccessListener(aVoid -> {
                                        Log.d(TAG, "✅ Destination count decremented: " + destination);
                                        callback.onSuccess();
                                    })
                                    .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
                        }
                    } else {
                        callback.onSuccess(); // Already doesn't exist
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void clearDestinations(OnCompleteCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onFailure("User not authenticated");
            return;
        }

        db.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .collection(Constants.COLLECTION_DESTINATIONS)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        doc.getReference().delete();
                    }
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // ==================== CALLBACK INTERFACES ====================

    public interface OnCompleteCallback {
        void onSuccess();
        void onFailure(String error);
    }

    public interface CountCallback {
        void onCount(int count);
    }

    public interface FavoriteCheckCallback {
        void onResult(boolean isFavorite);
    }

    // ==================== SIGN OUT ====================

    public void signOut() {
        mAuth.signOut();
    }
}
