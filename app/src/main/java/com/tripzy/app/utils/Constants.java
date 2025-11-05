package com.tripzy.app.utils;

public class Constants {
    // ============ API KEYS ============
    public static final String GOOGLE_MAPS_API_KEY = "AIzaSyAX_WnI2STWNoHvs33xtn2rV_sEJxqwhMg";
    public static final String GOOGLE_PLACES_API_KEY = "AIzaSyAX_WnI2STWNoHvs33xtn2rV_sEJxqwhMg";
    public static final String GEMINI_API_KEY = "AIzaSyBKzamMiqFjjSzc4HNsj_nOTgcZMdUbZ6A";

    // ============ API ENDPOINTS ============
    // Using Gemini 2.5 Flash (Latest, fastest, best for your use case)
    public static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1/models/gemini-2.5-flash:generateContent";

    // ============ PLACE TYPES ============
    public static final String TYPE_RESTAURANT = "restaurant";
    public static final String TYPE_HOTEL = "lodging";
    public static final String TYPE_ATTRACTION = "tourist_attraction";
    public static final String TYPE_ATM = "atm";
    public static final String TYPE_GAS_STATION = "gas_station";
    public static final String TYPE_HOSPITAL = "hospital";
    public static final String TYPE_PHARMACY = "pharmacy";
    public static final String TYPE_CAFE = "cafe";
    public static final String TYPE_BAR = "bar";
    public static final String TYPE_MUSEUM = "museum";
    public static final String TYPE_PARK = "park";
    public static final String TYPE_SHOPPING = "shopping_mall";

    // ============ SEARCH SETTINGS ============
    public static final int DEFAULT_SEARCH_RADIUS = 5000;
    public static final int EXTENDED_SEARCH_RADIUS = 10000;

    // ============ FIREBASE COLLECTIONS ============
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_FAVORITES = "favorites";
    public static final String COLLECTION_TRIPS = "trips";
    public static final String COLLECTION_REVIEWS = "reviews";
    public static final String COLLECTION_TRIP_HISTORY = "tripHistory";  // ✅ MOVED HERE
    public static final String COLLECTION_DESTINATIONS = "destinations";  // ✅ MOVED HERE

    // ============ NOTIFICATION SETTINGS ============
    public static final String NOTIFICATION_CHANNEL_ID = "trip_reminders";
    public static final String NOTIFICATION_CHANNEL_NAME = "Trip Reminders";
}
