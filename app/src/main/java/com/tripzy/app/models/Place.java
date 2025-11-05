package com.tripzy.app.models;

import com.google.android.gms.maps.model.LatLng;
import java.io.Serializable;
import java.util.List;

public class Place implements Serializable {
    private String id;
    private String placeId;
    private String name;
    private String address;
    private transient LatLng latLng; // transient because LatLng is not Serializable
    private double latitude;
    private double longitude;
    private float rating;
    private String phoneNumber;
    private String website;
    private List<String> photoUrls;
    private String photoReference;
    private String photoUrl;
    private String category;
    private boolean isFavorite;
    private String openingHours;
    private String priceLevel;
    private float distance;

    public Place() {
    }

    // Constructor for Firebase operations
    public Place(String placeId, String name, String address, String category,
                 double rating, String photoUrl, double latitude, double longitude) {
        this.placeId = placeId;
        this.id = placeId;
        this.name = name;
        this.address = address;
        this.category = category;
        this.rating = (float) rating;
        this.photoUrl = photoUrl;
        this.latitude = latitude;
        this.longitude = longitude;
        this.latLng = new LatLng(latitude, longitude);
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getPlaceId() {
        return placeId != null ? placeId : id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public LatLng getLatLng() {
        // Recreate LatLng if it's null (after serialization)
        if (latLng == null && latitude != 0 && longitude != 0) {
            latLng = new LatLng(latitude, longitude);
        }
        return latLng;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public float getRating() {
        return rating;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getWebsite() {
        return website;
    }

    public List<String> getPhotoUrls() {
        return photoUrls;
    }

    public String getPhotoReference() {
        return photoReference;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public String getCategory() {
        return category;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public String getOpeningHours() {
        return openingHours;
    }

    public String getPriceLevel() {
        return priceLevel;
    }

    public float getDistance() {
        return distance;
    }

    public int getPriceLevelNumeric() {
        if (priceLevel == null || priceLevel.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(priceLevel);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // Setters
    public void setId(String id) {
        this.id = id;
        if (this.placeId == null) {
            this.placeId = id;
        }
    }

    public void setPlaceId(String placeId) {
        this.placeId = placeId;
        if (this.id == null) {
            this.id = placeId;
        }
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public void setLatLng(LatLng latLng) {
        this.latLng = latLng;
        if (latLng != null) {
            this.latitude = latLng.latitude;
            this.longitude = latLng.longitude;
        }
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public void setRating(float rating) {
        this.rating = rating;
    }

    public void setRating(double rating) {
        this.rating = (float) rating;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public void setPhotoUrls(List<String> photoUrls) {
        this.photoUrls = photoUrls;
    }

    public void setPhotoReference(String photoReference) {
        this.photoReference = photoReference;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }

    public void setOpeningHours(String openingHours) {
        this.openingHours = openingHours;
    }

    public void setPriceLevel(String priceLevel) {
        this.priceLevel = priceLevel;
    }

    public void setDistance(float distance) {
        this.distance = distance;
    }
}
