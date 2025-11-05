package com.tripzy.app.discover;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.tripzy.app.DiscoverFragment;
import com.tripzy.app.R;
import com.tripzy.app.models.Place;
import com.tripzy.app.utils.Constants;
import com.tripzy.app.utils.FirebaseManager;
import java.util.List;

public class PlacesAdapter extends RecyclerView.Adapter<PlacesAdapter.PlaceViewHolder> {

    private static final String TAG = "PlacesAdapter";
    private List<Place> places;
    private OnPlaceClickListener listener;
    private Fragment fragment;
    private FirebaseManager firebaseManager;

    public interface OnPlaceClickListener {
        void onPlaceClick(Place place);
    }

    public PlacesAdapter(List<Place> places, OnPlaceClickListener listener, Fragment fragment) {
        this.places = places;
        this.listener = listener;
        this.fragment = fragment;
        this.firebaseManager = FirebaseManager.getInstance();
    }

    @NonNull
    @Override
    public PlaceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_place, parent, false);
        return new PlaceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlaceViewHolder holder, int position) {
        Place place = places.get(position);
        holder.bind(place);
    }

    @Override
    public int getItemCount() {
        return places.size();
    }

    public void updatePlaces(List<Place> newPlaces) {
        this.places = newPlaces;
        notifyDataSetChanged();
    }

    class PlaceViewHolder extends RecyclerView.ViewHolder {
        // ✅ REMOVED addressTextView
        private TextView placeNameTextView, distanceTextView, categoryTextView,
                ratingTextView, priceTextView;
        private ImageView placeImageView;
        private ImageButton favoriteButton;
        private Place currentPlace;

        public PlaceViewHolder(@NonNull View itemView) {
            super(itemView);

            placeNameTextView = itemView.findViewById(R.id.placeNameTextView);
            distanceTextView = itemView.findViewById(R.id.distanceTextView);
            categoryTextView = itemView.findViewById(R.id.categoryTextView);
            ratingTextView = itemView.findViewById(R.id.ratingTextView);
            priceTextView = itemView.findViewById(R.id.priceTextView);
            // ✅ REMOVED addressTextView initialization
            placeImageView = itemView.findViewById(R.id.placeImageView);
            favoriteButton = itemView.findViewById(R.id.favoriteButton);

            // Click on card to view details
            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onPlaceClick(places.get(position));
                }
            });

            // Long click for navigation options
            itemView.setOnLongClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    Place place = places.get(position);
                    showNavigationOptions(v.getContext(), place);
                }
                return true;
            });

            // Click on favorite button
            favoriteButton.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    Place place = places.get(position);
                    toggleFavorite(v.getContext(), place);
                }
            });
        }

        public void bind(Place place) {
            this.currentPlace = place;

            // Set place name
            placeNameTextView.setText(place.getName());

            // ✅ REMOVED address code completely

            // Set category with emoji
            if (place.getCategory() != null && !place.getCategory().isEmpty()) {
                String categoryEmoji = getCategoryEmoji(place.getCategory());
                categoryTextView.setText(categoryEmoji + " " + place.getCategory());
                categoryTextView.setVisibility(View.VISIBLE);
            } else {
                categoryTextView.setVisibility(View.VISIBLE);
                categoryTextView.setText("🏛️ Attraction");
            }

            // Set rating
            if (place.getRating() > 0) {
                ratingTextView.setText(String.format("%.1f", place.getRating()));
            } else {
                ratingTextView.setText("N/A");
            }

            // Set distance
            if (place.getDistance() > 0) {
                if (place.getDistance() < 1) {
                    distanceTextView.setText(String.format("%.0f m away", place.getDistance() * 1000));
                } else {
                    distanceTextView.setText(String.format("%.1f km away", place.getDistance()));
                }
            } else {
                distanceTextView.setText("Nearby");
            }

            // Set price level
            int priceLevel = place.getPriceLevelNumeric();
            if (priceLevel > 0) {
                String priceEmoji = "";
                for (int i = 0; i < priceLevel; i++) {
                    priceEmoji += "💰";
                }
                priceTextView.setText(priceEmoji);
                priceTextView.setVisibility(View.VISIBLE);
            } else {
                priceTextView.setVisibility(View.GONE);
            }

            // Load place image using Glide
            if (place.getPhotoReference() != null && !place.getPhotoReference().isEmpty()) {
                String photoUrl = "https://maps.googleapis.com/maps/api/place/photo?maxwidth=400&photoreference="
                        + place.getPhotoReference() + "&key=" + Constants.GOOGLE_MAPS_API_KEY;

                Glide.with(itemView.getContext())
                        .load(photoUrl)
                        .placeholder(R.drawable.ic_place_placeholder)
                        .error(R.drawable.ic_place_placeholder)
                        .centerCrop()
                        .into(placeImageView);
            } else if (place.getPhotoUrl() != null && !place.getPhotoUrl().isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(place.getPhotoUrl())
                        .placeholder(R.drawable.ic_place_placeholder)
                        .error(R.drawable.ic_place_placeholder)
                        .centerCrop()
                        .into(placeImageView);
            } else {
                placeImageView.setImageResource(R.drawable.ic_place_placeholder);
            }

            // Check if place is in Firebase favorites
            if (place.getPlaceId() != null && !place.getPlaceId().isEmpty()) {
                firebaseManager.isFavorite(place.getPlaceId(), new FirebaseManager.FavoriteCheckCallback() {
                    @Override
                    public void onResult(boolean isFavorite) {
                        place.setFavorite(isFavorite);
                        updateFavoriteIcon(isFavorite);
                    }
                });
            } else {
                updateFavoriteIcon(false);
            }
        }

        private String getCategoryEmoji(String category) {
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

        private void updateFavoriteIcon(boolean isFavorite) {
            if (isFavorite) {
                favoriteButton.setImageResource(R.drawable.ic_favorite_filled);
            } else {
                favoriteButton.setImageResource(R.drawable.ic_favorite_outline);
            }
        }

        private void showNavigationOptions(Context context, Place place) {
            if (place.getLatLng() == null) {
                Toast.makeText(context, "Location not available for this place", Toast.LENGTH_SHORT).show();
                return;
            }

            new AlertDialog.Builder(context)
                    .setTitle("Navigate to " + place.getName())
                    .setMessage("Choose how you want to navigate:")
                    .setPositiveButton("🗺️ Google Maps", (dialog, which) -> {
                        openGoogleMapsNavigation(context, place);
                    })
                    .setNegativeButton("📍 View on Map", (dialog, which) -> {
                        showOnAppMap(context, place);
                    })
                    .setNeutralButton("Cancel", null)
                    .show();
        }

        private void openGoogleMapsNavigation(Context context, Place place) {
            Uri gmmIntentUri = Uri.parse("google.navigation:q=" +
                    place.getLatLng().latitude + "," + place.getLatLng().longitude +
                    "&mode=d");

            Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
            mapIntent.setPackage("com.google.android.apps.maps");

            if (mapIntent.resolveActivity(context.getPackageManager()) != null) {
                context.startActivity(mapIntent);
                Toast.makeText(context, "🗺️ Opening Google Maps navigation...", Toast.LENGTH_SHORT).show();
            } else {
                Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" +
                        place.getLatLng().latitude + "," + place.getLatLng().longitude);
                Intent webIntent = new Intent(Intent.ACTION_VIEW, webUri);
                context.startActivity(webIntent);
                Toast.makeText(context, "Opening in browser", Toast.LENGTH_SHORT).show();
            }
        }

        private void showOnAppMap(Context context, Place place) {
            if (fragment instanceof DiscoverFragment) {
                DiscoverFragment discoverFragment = (DiscoverFragment) fragment;
                discoverFragment.showPlaceOnMap(place);
            } else {
                if (listener != null) {
                    listener.onPlaceClick(place);
                }
                Toast.makeText(context, "Map view not available", Toast.LENGTH_SHORT).show();
            }
        }

        private void toggleFavorite(Context context, Place place) {
            Log.d(TAG, "Toggle favorite clicked for: " + place.getName());

            if (place.getPlaceId() == null || place.getPlaceId().isEmpty()) {
                Toast.makeText(context, "Unable to save favorite - invalid place", Toast.LENGTH_SHORT).show();
                return;
            }

            firebaseManager.isFavorite(place.getPlaceId(), new FirebaseManager.FavoriteCheckCallback() {
                @Override
                public void onResult(boolean isFavorite) {
                    if (isFavorite) {
                        firebaseManager.removeFavorite(place.getPlaceId(), new FirebaseManager.OnCompleteCallback() {
                            @Override
                            public void onSuccess() {
                                place.setFavorite(false);
                                updateFavoriteIcon(false);
                                Toast.makeText(context, "💔 Removed from favorites", Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onFailure(String error) {
                                Toast.makeText(context, "Error: " + error, Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        firebaseManager.saveFavorite(place, new FirebaseManager.OnCompleteCallback() {
                            @Override
                            public void onSuccess() {
                                place.setFavorite(true);
                                updateFavoriteIcon(true);
                                Toast.makeText(context, "❤️ Added to favorites", Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onFailure(String error) {
                                Toast.makeText(context, "Error: " + error, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                }
            });
        }
    }
}
