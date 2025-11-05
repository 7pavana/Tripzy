package com.tripzy.app.utils;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.android.gms.maps.model.LatLng;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.tripzy.app.models.Place;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FavoritesManager {

    private static final String PREFS_NAME = "TripzyFavorites";
    private static final String KEY_FAVORITES = "favorite_places";

    private static FavoritesManager instance;
    private SharedPreferences preferences;
    private Gson gson;
    private Set<String> favoriteIds; // Cache of favorite IDs for quick lookup

    private FavoritesManager(Context context) {
        preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        gson = new Gson();
        favoriteIds = loadFavoriteIds();
    }

    public static synchronized FavoritesManager getInstance(Context context) {
        if (instance == null) {
            instance = new FavoritesManager(context.getApplicationContext());
        }
        return instance;
    }

    // Add place to favorites
    public void addFavorite(Place place) {
        List<Place> favorites = getFavorites();

        // Check if already exists
        boolean exists = false;
        for (Place p : favorites) {
            if (p.getId().equals(place.getId())) {
                exists = true;
                break;
            }
        }

        if (!exists) {
            favorites.add(place);
            saveFavorites(favorites);
            favoriteIds.add(place.getId());
        }
    }

    // Remove place from favorites
    public void removeFavorite(String placeId) {
        List<Place> favorites = getFavorites();
        List<Place> updated = new ArrayList<>();

        for (Place place : favorites) {
            if (!place.getId().equals(placeId)) {
                updated.add(place);
            }
        }

        saveFavorites(updated);
        favoriteIds.remove(placeId);
    }

    // Check if place is favorite
    public boolean isFavorite(String placeId) {
        return favoriteIds.contains(placeId);
    }

    // Get all favorites
    public List<Place> getFavorites() {
        String json = preferences.getString(KEY_FAVORITES, null);
        if (json == null) {
            return new ArrayList<>();
        }

        Type listType = new TypeToken<List<Place>>() {}.getType();
        return gson.fromJson(json, listType);
    }

    // Save favorites to SharedPreferences
    private void saveFavorites(List<Place> favorites) {
        String json = gson.toJson(favorites);
        preferences.edit().putString(KEY_FAVORITES, json).apply();
    }

    // Load favorite IDs for quick lookup
    private Set<String> loadFavoriteIds() {
        Set<String> ids = new HashSet<>();
        List<Place> favorites = getFavorites();
        for (Place place : favorites) {
            ids.add(place.getId());
        }
        return ids;
    }

    // Clear all favorites
    public void clearAllFavorites() {
        preferences.edit().clear().apply();
        favoriteIds.clear();
    }

    // Get favorites count
    public int getFavoritesCount() {
        return favoriteIds.size();
    }
}
