package com.tripzy.app.models;

import java.util.List;

public class ItineraryDay {
    private int dayNumber;
    private String title;
    private String date;
    private List<ItineraryItem> items;
    private double totalCost;

    public ItineraryDay() {
    }

    // Getters
    public int getDayNumber() {
        return dayNumber;
    }

    public String getTitle() {
        return title;
    }

    public String getDate() {
        return date;
    }

    public List<ItineraryItem> getItems() {
        return items;
    }

    public double getTotalCost() {
        return totalCost;
    }

    // Setters
    public void setDayNumber(int dayNumber) {
        this.dayNumber = dayNumber;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public void setItems(List<ItineraryItem> items) {
        this.items = items;
    }

    public void setTotalCost(double totalCost) {
        this.totalCost = totalCost;
    }
}
