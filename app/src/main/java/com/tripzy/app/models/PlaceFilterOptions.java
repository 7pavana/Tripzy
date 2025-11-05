package com.tripzy.app.models;

public class PlaceFilterOptions {
    private int minPriceLevel = 0;  // 0-4 ($ to $$$$)
    private int maxPriceLevel = 4;
    private float minRating = 0.0f;  // 0.0 - 5.0
    private String sortBy = "distance"; // "distance", "rating", "price"

    public int getMinPriceLevel() {
        return minPriceLevel;
    }

    public void setMinPriceLevel(int minPriceLevel) {
        this.minPriceLevel = minPriceLevel;
    }

    public int getMaxPriceLevel() {
        return maxPriceLevel;
    }

    public void setMaxPriceLevel(int maxPriceLevel) {
        this.maxPriceLevel = maxPriceLevel;
    }

    public float getMinRating() {
        return minRating;
    }

    public void setMinRating(float minRating) {
        this.minRating = minRating;
    }

    public String getSortBy() {
        return sortBy;
    }

    public void setSortBy(String sortBy) {
        this.sortBy = sortBy;
    }

    public void reset() {
        minPriceLevel = 0;
        maxPriceLevel = 4;
        minRating = 0.0f;
        sortBy = "distance";
    }
}
