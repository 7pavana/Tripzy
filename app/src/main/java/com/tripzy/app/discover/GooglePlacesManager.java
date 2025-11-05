package com.tripzy.app.discover;

import android.content.Context;
import android.util.Log;
import com.google.android.gms.maps.model.LatLng;
import com.tripzy.app.models.Place;
import com.tripzy.app.utils.Constants;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class GooglePlacesManager {
    private static GooglePlacesManager instance;
    private OkHttpClient client;

    public interface PlacesCallback {
        void onSuccess(List<Place> places);
        void onError(String error);
    }

    private GooglePlacesManager() {
        client = new OkHttpClient();
    }

    public static GooglePlacesManager getInstance(Context context) {
        if (instance == null) {
            instance = new GooglePlacesManager();
        }
        return instance;
    }

    public void searchNearbyPlaces(LatLng location, String type, int radius, PlacesCallback callback) {
        String base = "https://maps.googleapis.com/maps/api/place/nearbysearch/json";
        String loc = location.latitude + "," + location.longitude;
        String key = Constants.GOOGLE_PLACES_API_KEY;
        String url = base + "?location=" + loc + "&radius=" + radius + "&type=" + type + "&key=" + key;

        Request req = new Request.Builder().url(url).build();

        client.newCall(req).enqueue(new Callback() {
            public void onFailure(Call call, IOException e) {
                Log.e("Places", "Error", e);
                callback.onError("Network error");
            }

            public void onResponse(Call call, Response resp) throws IOException {
                try {
                    String body = resp.body().string();
                    Log.d("Places", "Response: " + body);
                    List<Place> places = parsePlaces(body);
                    callback.onSuccess(places);
                } catch (Exception e) {
                    Log.e("Places", "Parse error", e);
                    callback.onError("Error parsing data");
                }
            }
        });
    }

    public void searchPlacesByKeyword(LatLng location, String keyword, int radius, PlacesCallback callback) {
        String base = "https://maps.googleapis.com/maps/api/place/nearbysearch/json";
        String loc = location.latitude + "," + location.longitude;
        String key = Constants.GOOGLE_PLACES_API_KEY;
        String url = base + "?location=" + loc + "&radius=" + radius + "&keyword=" + keyword + "&key=" + key;

        Request req = new Request.Builder().url(url).build();

        client.newCall(req).enqueue(new Callback() {
            public void onFailure(Call call, IOException e) {
                Log.e("Places", "Error", e);
                callback.onError("Network error");
            }

            public void onResponse(Call call, Response resp) throws IOException {
                try {
                    String body = resp.body().string();
                    Log.d("Places", "Response: " + body);
                    List<Place> places = parsePlaces(body);
                    callback.onSuccess(places);
                } catch (Exception e) {
                    Log.e("Places", "Parse error", e);
                    callback.onError("Error parsing data");
                }
            }
        });
    }

    private List<Place> parsePlaces(String body) throws Exception {
        JSONObject json = new JSONObject(body);
        JSONArray results = json.getJSONArray("results");
        List<Place> places = new ArrayList<>();

        for (int i = 0; i < results.length(); i++) {
            JSONObject p = results.getJSONObject(i);
            Place place = new Place();

            // Set BOTH id and placeId
            String placeId = p.optString("place_id", "");
            place.setId(placeId);
            place.setPlaceId(placeId);

            place.setName(p.optString("name", "Unknown"));
            place.setAddress(p.optString("vicinity", ""));
            place.setRating(p.optDouble("rating", 0.0));

            // ✅ NEW: Parse price level
            if (p.has("price_level")) {
                int priceLevel = p.getInt("price_level");
                place.setPriceLevel(getPriceLevelString(priceLevel));
            } else {
                place.setPriceLevel("$");
            }

            // Extract and set category/type
            if (p.has("types")) {
                JSONArray types = p.getJSONArray("types");
                if (types.length() > 0) {
                    place.setCategory(types.getString(0));
                }
            }

            JSONObject loc = p.getJSONObject("geometry").getJSONObject("location");
            double lat = loc.getDouble("lat");
            double lng = loc.getDouble("lng");
            place.setLatitude(lat);
            place.setLongitude(lng);
            place.setLatLng(new LatLng(lat, lng));

            if (p.has("photos")) {
                JSONArray photos = p.getJSONArray("photos");
                if (photos.length() > 0) {
                    String ref = photos.getJSONObject(0).getString("photo_reference");
                    place.setPhotoReference(ref);

                    // Build full photo URL
                    String photoUrl = "https://maps.googleapis.com/maps/api/place/photo" +
                            "?maxwidth=400" +
                            "&photoreference=" + ref +
                            "&key=" + Constants.GOOGLE_PLACES_API_KEY;
                    place.setPhotoUrl(photoUrl);
                }
            }

            places.add(place);
        }

        return places;
    }

    // ✅ NEW: Convert numeric price level to string
    private String getPriceLevelString(int priceLevel) {
        switch (priceLevel) {
            case 0: return "$";
            case 1: return "$";
            case 2: return "$$";
            case 3: return "$$$";
            case 4: return "$$$$";
            default: return "$";
        }
    }

    // ✅ NEW: Convert string price level to numeric
    public static int getPriceLevelNumeric(String priceLevel) {
        if (priceLevel == null) return 0;
        switch (priceLevel) {
            case "$": return 1;
            case "$$": return 2;
            case "$$$": return 3;
            case "$$$$": return 4;
            default: return 0;
        }
    }
}
