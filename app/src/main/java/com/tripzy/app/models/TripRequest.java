package com.tripzy.app.models;

public class TripRequest {
    private String destination;
    private int days;
    private String budget;  // Changed from double to String
    private String interests;
    private long timestamp;

    // Constructor
    public TripRequest(String destination, int days, String budget, String interests) {
        this.destination = destination;
        this.days = days;
        this.budget = budget;
        this.interests = interests;
        this.timestamp = System.currentTimeMillis();
    }

    // Getters
    public String getDestination() {
        return destination;
    }

    public int getDays() {
        return days;
    }

    public String getBudget() {
        return budget;
    }

    public String getInterests() {
        return interests;
    }

    public long getTimestamp() {
        return timestamp;
    }

    // Setters
    public void setDestination(String destination) {
        this.destination = destination;
    }

    public void setDays(int days) {
        this.days = days;
    }

    public void setBudget(String budget) {
        this.budget = budget;
    }

    public void setInterests(String interests) {
        this.interests = interests;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
