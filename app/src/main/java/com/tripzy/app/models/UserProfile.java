package com.tripzy.app.models;

public class UserProfile {
    private String userId;
    private String name;
    private String email;
    private String profilePicture;
    private long createdAt;
    private long lastLogin;
    private String lastSearchedLocation;

    // Empty constructor required for Firestore
    public UserProfile() {
    }

    public UserProfile(String userId, String name, String email, String profilePicture,
                       long createdAt, long lastLogin, String lastSearchedLocation) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.profilePicture = profilePicture;
        this.createdAt = createdAt;
        this.lastLogin = lastLogin;
        this.lastSearchedLocation = lastSearchedLocation;
    }

    // Getters and Setters
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getProfilePicture() { return profilePicture; }
    public void setProfilePicture(String profilePicture) { this.profilePicture = profilePicture; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getLastLogin() { return lastLogin; }
    public void setLastLogin(long lastLogin) { this.lastLogin = lastLogin; }

    public String getLastSearchedLocation() { return lastSearchedLocation; }
    public void setLastSearchedLocation(String lastSearchedLocation) {
        this.lastSearchedLocation = lastSearchedLocation;
    }
}
