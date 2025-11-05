package com.tripzy.app.discover;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.bumptech.glide.Glide;
import com.google.android.gms.maps.model.LatLng;
import com.tripzy.app.R;
import com.tripzy.app.models.Place;
import com.tripzy.app.utils.Constants;
import com.tripzy.app.utils.FirebaseManager;

public class PlaceDetailsActivity extends AppCompatActivity {

    private static final String TAG = "PlaceDetailsActivity";
    private static final String EXTRA_PLACE_ID = "place_id";
    private static final String EXTRA_PLACE_NAME = "place_name";
    private static final String EXTRA_PLACE_ADDRESS = "place_address";
    private static final String EXTRA_PLACE_CATEGORY = "place_category";
    private static final String EXTRA_PLACE_RATING = "place_rating";
    private static final String EXTRA_PLACE_LAT = "place_lat";
    private static final String EXTRA_PLACE_LNG = "place_lng";
    private static final String EXTRA_PLACE_PHOTO_URL = "place_photo_url";
    private static final String EXTRA_PLACE_PHOTO_REF = "place_photo_ref";
    private static final String EXTRA_PLACE_PHONE = "place_phone";
    private static final String EXTRA_PLACE_WEBSITE = "place_website";

    private Toolbar toolbar;
    private TextView nameText, addressText, categoryText, ratingText, phoneText, websiteText, placeDescription;
    private RatingBar ratingBar;
    private ImageView placeImage;
    private ImageButton favoriteIcon;
    private Button btnGetDirections;
    private LinearLayout phoneSection, websiteSection;

    private LatLng placeLocation;
    private String placeName;
    private Place currentPlace;
    private boolean isFavorite = false;
    private FirebaseManager firebaseManager;

    public static void start(Context context, Place place) {
        Intent intent = new Intent(context, PlaceDetailsActivity.class);
        intent.putExtra(EXTRA_PLACE_ID, place.getId());
        intent.putExtra(EXTRA_PLACE_NAME, place.getName());
        intent.putExtra(EXTRA_PLACE_ADDRESS, place.getAddress());
        intent.putExtra(EXTRA_PLACE_CATEGORY, place.getCategory());
        intent.putExtra(EXTRA_PLACE_RATING, place.getRating());
        intent.putExtra(EXTRA_PLACE_PHOTO_URL, place.getPhotoUrl());
        intent.putExtra(EXTRA_PLACE_PHOTO_REF, place.getPhotoReference());
        intent.putExtra(EXTRA_PLACE_PHONE, place.getPhoneNumber());
        intent.putExtra(EXTRA_PLACE_WEBSITE, place.getWebsite());

        // Pass coordinates
        if (place.getLatLng() != null) {
            intent.putExtra(EXTRA_PLACE_LAT, place.getLatLng().latitude);
            intent.putExtra(EXTRA_PLACE_LNG, place.getLatLng().longitude);
        }

        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_place_details);

        firebaseManager = FirebaseManager.getInstance();

        initializeViews();
        setupToolbar();
        loadPlaceData();
        setupDirectionsButton();
        setupFavoriteButton();
        checkIfFavorite();
    }

    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        nameText = findViewById(R.id.place_name);
        addressText = findViewById(R.id.place_address);
        categoryText = findViewById(R.id.place_category);
       ratingBar = findViewById(R.id.place_rating);
        ratingText = findViewById(R.id.place_rating_text);
        placeImage = findViewById(R.id.placeImageView);  // ✅ Correct

        favoriteIcon = findViewById(R.id.favorite_icon);
        btnGetDirections = findViewById(R.id.btn_get_directions);
        phoneSection = findViewById(R.id.phone_section);
        websiteSection = findViewById(R.id.website_section);
        phoneText = findViewById(R.id.place_phone);
        websiteText = findViewById(R.id.place_website);
        placeDescription = findViewById(R.id.place_description);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);

        // Enable back button
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle(""); // Remove default title (we use custom TextView)
        }

        // Handle back button click
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void loadPlaceData() {
        Intent intent = getIntent();
        if (intent != null) {
            String id = intent.getStringExtra(EXTRA_PLACE_ID);
            String name = intent.getStringExtra(EXTRA_PLACE_NAME);
            String address = intent.getStringExtra(EXTRA_PLACE_ADDRESS);
            String category = intent.getStringExtra(EXTRA_PLACE_CATEGORY);
            float rating = intent.getFloatExtra(EXTRA_PLACE_RATING, 0.0f);
            String photoUrl = intent.getStringExtra(EXTRA_PLACE_PHOTO_URL);
            String photoRef = intent.getStringExtra(EXTRA_PLACE_PHOTO_REF);
            String phone = intent.getStringExtra(EXTRA_PLACE_PHONE);
            String website = intent.getStringExtra(EXTRA_PLACE_WEBSITE);

            Log.d(TAG, "📍 Loading place data - ID: " + id);

            // Get coordinates
            if (intent.hasExtra(EXTRA_PLACE_LAT) && intent.hasExtra(EXTRA_PLACE_LNG)) {
                double lat = intent.getDoubleExtra(EXTRA_PLACE_LAT, 0.0);
                double lng = intent.getDoubleExtra(EXTRA_PLACE_LNG, 0.0);
                placeLocation = new LatLng(lat, lng);
            }

            // Create Place object
            currentPlace = new Place();
            currentPlace.setId(id);
            currentPlace.setPlaceId(id);
            currentPlace.setName(name);
            currentPlace.setAddress(address);
            currentPlace.setCategory(category);
            currentPlace.setRating(rating);
            currentPlace.setPhotoUrl(photoUrl);
            currentPlace.setPhotoReference(photoRef);
            currentPlace.setPhoneNumber(phone);
            currentPlace.setWebsite(website);
            if (placeLocation != null) {
                currentPlace.setLatLng(placeLocation);
                currentPlace.setLatitude(placeLocation.latitude);
                currentPlace.setLongitude(placeLocation.longitude);
            }

            Log.d(TAG, "✅ Place object created - PlaceId: " + currentPlace.getPlaceId());

            placeName = name;

            // Set data to views
            nameText.setText(name != null ? name : "Unknown Place");
            addressText.setText(address != null ? address : "Address not available");

            // Category with emoji
            String categoryEmoji = getCategoryEmoji(category);
            categoryText.setText(categoryEmoji + " " + (category != null ? category.toUpperCase() : "CATEGORY"));

            // Rating
            ratingBar.setRating(rating);
            ratingText.setText(String.format("%.1f", rating));

            // Smart Description
            String description = getSmartDescription(category, name, rating);
            placeDescription.setText(description);

            // ✅ Load place image using Glide - NEW
            loadPlaceImage(photoUrl, photoRef);

            // Phone number
            if (phone != null && !phone.isEmpty()) {
                phoneText.setText(phone);
                phoneSection.setVisibility(View.VISIBLE);
                phoneSection.setOnClickListener(v -> {
                    Intent phoneIntent = new Intent(Intent.ACTION_DIAL);
                    phoneIntent.setData(Uri.parse("tel:" + phone));
                    startActivity(phoneIntent);
                });
            } else {
                phoneSection.setVisibility(View.GONE);
            }

            // Website
            if (website != null && !website.isEmpty()) {
                websiteText.setText(website);
                websiteSection.setVisibility(View.VISIBLE);
                websiteSection.setOnClickListener(v -> {
                    Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(website));
                    startActivity(webIntent);
                });
            } else {
                websiteSection.setVisibility(View.GONE);
            }
        }
    }

    // ✅ NEW METHOD - Load place image
    private void loadPlaceImage(String photoUrl, String photoRef) {
        if (photoUrl != null && !photoUrl.isEmpty()) {
            // Use direct photo URL if available
            Glide.with(this)
                    .load(photoUrl)
                    .placeholder(R.drawable.ic_place_placeholder)
                    .error(R.drawable.ic_place_placeholder)
                    .centerCrop()
                    .into(placeImage);
        } else if (photoRef != null && !photoRef.isEmpty()) {
            // Build photo URL from reference
            String fullPhotoUrl = "https://maps.googleapis.com/maps/api/place/photo?maxwidth=800&photoreference="
                    + photoRef + "&key=" + Constants.GOOGLE_MAPS_API_KEY;

            Glide.with(this)
                    .load(fullPhotoUrl)
                    .placeholder(R.drawable.ic_place_placeholder)
                    .error(R.drawable.ic_place_placeholder)
                    .centerCrop()
                    .into(placeImage);
        } else {
            // Use placeholder if no photo available
            placeImage.setImageResource(R.drawable.ic_place_placeholder);
        }
    }

    private String getCategoryEmoji(String category) {
        if (category == null) return "📍";
        String categoryLower = category.toLowerCase();
        if (categoryLower.contains("restaurant") || categoryLower.contains("food")) {
            return "🍽️";
        } else if (categoryLower.contains("hotel") || categoryLower.contains("lodging")) {
            return "🏨";
        } else if (categoryLower.contains("cafe") || categoryLower.contains("coffee")) {
            return "☕";
        } else if (categoryLower.contains("hospital") || categoryLower.contains("medical")) {
            return "🏥";
        } else if (categoryLower.contains("atm") || categoryLower.contains("bank")) {
            return "🏧";
        } else if (categoryLower.contains("petrol") || categoryLower.contains("gas")) {
            return "⛽";
        } else if (categoryLower.contains("attraction") || categoryLower.contains("museum")) {
            return "🏛️";
        }
        return "📍";
    }

    private String getSmartDescription(String category, String name, float rating) {
        if (category == null) category = "";
        String categoryLower = category.toLowerCase();

        // Restaurant descriptions
        if (categoryLower.contains("restaurant") || categoryLower.contains("food")) {
            if (rating >= 4.5f) {
                return "A highly-rated dining destination offering exceptional cuisine and memorable experiences. " +
                        "Perfect for food lovers looking for quality meals and great ambiance.";
            } else if (rating >= 4.0f) {
                return "A popular restaurant known for its delicious food and welcoming atmosphere. " +
                        "Great choice for casual dining with family and friends.";
            } else {
                return "A local dining spot offering authentic flavors and home-style cooking. " +
                        "Experience traditional cuisine in a comfortable setting.";
            }
        }

        // Hotel/Lodging descriptions
        else if (categoryLower.contains("hotel") || categoryLower.contains("lodging")) {
            if (rating >= 4.5f) {
                return "A premium accommodation offering luxurious rooms, excellent service, and top-notch amenities. " +
                        "Ideal for travelers seeking comfort and convenience during their stay.";
            } else if (rating >= 4.0f) {
                return "Comfortable accommodation with modern facilities and friendly staff. " +
                        "Perfect for both business and leisure travelers looking for a pleasant stay.";
            } else {
                return "Convenient lodging option with essential amenities for budget-conscious travelers. " +
                        "A practical choice for your accommodation needs.";
            }
        }

        // Cafe descriptions
        else if (categoryLower.contains("cafe") || categoryLower.contains("coffee")) {
            return "A cozy cafe perfect for coffee lovers and casual meetups. " +
                    "Enjoy freshly brewed beverages, light snacks, and a relaxing atmosphere. " +
                    "Great spot for work, study, or catching up with friends.";
        }

        // Tourist attractions
        else if (categoryLower.contains("attraction") || categoryLower.contains("museum") ||
                categoryLower.contains("park") || categoryLower.contains("temple")) {
            return "A must-visit attraction showcasing the local culture, history, and beauty. " +
                    "Perfect for tourists and explorers looking to discover unique experiences. " +
                    "Don't miss this memorable destination during your trip!";
        }

        // Hospital descriptions
        else if (categoryLower.contains("hospital") || categoryLower.contains("medical")) {
            return "Medical facility providing healthcare services and emergency care. " +
                    "Equipped with modern medical equipment and experienced healthcare professionals.";
        }

        // ATM descriptions
        else if (categoryLower.contains("atm") || categoryLower.contains("bank")) {
            return "Convenient ATM location for cash withdrawals and banking services. " +
                    "Available 24/7 for your financial needs.";
        }

        // Petrol station descriptions
        else if (categoryLower.contains("petrol") || categoryLower.contains("gas") ||
                categoryLower.contains("fuel")) {
            return "Fuel station offering gasoline, diesel, and basic convenience items. " +
                    "Open for travelers and commuters needing to refuel.";
        }

        // Default description
        else {
            return "A notable location in the area. " + (name != null ? name : "This place") + " is a recommended destination " +
                    "worth visiting during your time here. Check it out to discover what makes this place special!";
        }
    }

    private void setupDirectionsButton() {
        btnGetDirections.setOnClickListener(v -> {
            if (placeLocation != null) {
                openGoogleMapsDirections();
            } else {
                Toast.makeText(this, "Location not available for this place", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupFavoriteButton() {
        favoriteIcon.setOnClickListener(v -> {
            Log.d(TAG, "⭐ Favorite icon clicked!");
            toggleFavorite();
        });
    }

    private void checkIfFavorite() {
        if (currentPlace == null || currentPlace.getPlaceId() == null) return;

        firebaseManager.isFavorite(currentPlace.getPlaceId(), new FirebaseManager.FavoriteCheckCallback() {
            @Override
            public void onResult(boolean favorite) {
                isFavorite = favorite;
                updateFavoriteIcon();
            }
        });
    }

    private void toggleFavorite() {
        Log.d(TAG, "🔵 toggleFavorite() called!");

        if (currentPlace == null) {
            Log.e(TAG, "❌ currentPlace is NULL!");
            Toast.makeText(this, "Unable to save favorite", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "Current place: " + currentPlace.getName());
        Log.d(TAG, "PlaceId: " + currentPlace.getPlaceId());
        Log.d(TAG, "Is currently favorite: " + isFavorite);

        if (isFavorite) {
            // Remove from favorites
            Log.d(TAG, "Removing from favorites...");
            firebaseManager.removeFavorite(currentPlace.getPlaceId(), new FirebaseManager.OnCompleteCallback() {
                @Override
                public void onSuccess() {
                    isFavorite = false;
                    updateFavoriteIcon();
                    Toast.makeText(PlaceDetailsActivity.this, "💔 Removed from favorites", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onFailure(String error) {
                    Log.e(TAG, "Error removing favorite: " + error);
                    Toast.makeText(PlaceDetailsActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            // Add to favorites
            Log.d(TAG, "Adding to favorites...");
            firebaseManager.saveFavorite(currentPlace, new FirebaseManager.OnCompleteCallback() {
                @Override
                public void onSuccess() {
                    Log.d(TAG, "✅ SUCCESS callback received!");
                    isFavorite = true;
                    updateFavoriteIcon();
                    Toast.makeText(PlaceDetailsActivity.this, "❤️ Added to favorites", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onFailure(String error) {
                    Log.e(TAG, "❌ FAILURE callback received: " + error);
                    Toast.makeText(PlaceDetailsActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void updateFavoriteIcon() {
        if (isFavorite) {
            favoriteIcon.setImageResource(R.drawable.ic_favorite_filled);
        } else {
            favoriteIcon.setImageResource(R.drawable.ic_favorite_outline);
        }
    }

    private void openGoogleMapsDirections() {
        // Create Google Maps navigation intent
        Uri gmmIntentUri = Uri.parse("google.navigation:q=" +
                placeLocation.latitude + "," + placeLocation.longitude + "&mode=d");

        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");

        // Check if Google Maps is installed
        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
            Toast.makeText(this, "🗺️ Opening directions to " + placeName, Toast.LENGTH_SHORT).show();
        } else {
            // Fallback to browser-based Google Maps
            Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" +
                    placeLocation.latitude + "," + placeLocation.longitude);
            Intent webIntent = new Intent(Intent.ACTION_VIEW, webUri);
            startActivity(webIntent);
            Toast.makeText(this, "Opening in browser", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        // Smooth slide animation
        overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
    }
}
