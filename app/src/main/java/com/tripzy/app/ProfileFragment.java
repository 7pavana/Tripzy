package com.tripzy.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseUser;
import com.tripzy.app.auth.LoginActivity;
import com.tripzy.app.models.UserProfile;
import com.tripzy.app.utils.FirebaseManager;
import com.tripzy.app.utils.DestinationTracker;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private static final String TAG = "ProfileFragment";

    private ImageView ivProfilePicture;
    private TextView tvUserName, tvUserEmail, tvJoinDate, tvLastLocation;
    private TextView tvFavoritesCount, tvTripsCount;
    private TextView tvInitials;
    private Button btnEditProfile, btnLogout;
    private ProgressBar progressBar;

    // ✅ NEW: Trending Destinations
    private LinearLayout trendingContainer;
    private DestinationTracker destinationTracker;

    private FirebaseManager firebaseManager;
    private UserProfile currentProfile;
    private Uri selectedImageUri;

    private ActivityResultLauncher<Intent> imagePickerLauncher;

    private final int[] COLORS = {
            Color.parseColor("#E91E63"), Color.parseColor("#9C27B0"),
            Color.parseColor("#673AB7"), Color.parseColor("#3F51B5"),
            Color.parseColor("#2196F3"), Color.parseColor("#00BCD4"),
            Color.parseColor("#009688"), Color.parseColor("#4CAF50"),
            Color.parseColor("#FF9800"), Color.parseColor("#FF5722")
    };

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        firebaseManager = FirebaseManager.getInstance();
        destinationTracker = new DestinationTracker(requireContext());

        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        selectedImageUri = result.getData().getData();
                        uploadProfilePicture();
                    }
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        initializeViews(view);
        setupClickListeners();
        loadUserProfile();
        loadTrendingDestinations();

        return view;
    }

    private void initializeViews(View view) {
        try {
            ivProfilePicture = view.findViewById(R.id.ivProfilePicture);
            tvInitials = view.findViewById(R.id.tvInitials);
            tvUserName = view.findViewById(R.id.tvUserName);
            tvUserEmail = view.findViewById(R.id.tvUserEmail);
            tvJoinDate = view.findViewById(R.id.tvJoinDate);
            tvLastLocation = view.findViewById(R.id.tvLastLocation);
            tvFavoritesCount = view.findViewById(R.id.tvFavoritesCount);
            tvTripsCount = view.findViewById(R.id.tvTripsCount);
            btnEditProfile = view.findViewById(R.id.btnEditProfile);
            btnLogout = view.findViewById(R.id.btnLogout);
            progressBar = view.findViewById(R.id.progressBar);
            trendingContainer = view.findViewById(R.id.trending_container);

            if (tvInitials == null) {
                Log.e(TAG, "tvInitials is null - check fragment_profile.xml");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error initializing views: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void setupClickListeners() {
        if (ivProfilePicture != null) {
            ivProfilePicture.setOnClickListener(v -> showProfilePictureOptions());
        }

        if (tvInitials != null) {
            tvInitials.setOnClickListener(v -> showProfilePictureOptions());
        }

        if (btnEditProfile != null) {
            btnEditProfile.setOnClickListener(v -> showEditProfileDialog());

            // TEMPORARY: Long-press to fix profile data
            btnEditProfile.setOnLongClickListener(v -> {
                fixProfile();
                return true;
            });
        }

        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> showLogoutConfirmation());
        }
    }

    private void loadUserProfile() {
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }

        firebaseManager.getUserProfile(new FirebaseManager.UserProfileCallback() {
            @Override
            public void onSuccess(UserProfile profile) {
                currentProfile = profile;
                updateUI(profile);
                loadStatistics();
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(String error) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }

                FirebaseUser user = firebaseManager.getCurrentUser();
                if (user != null) {
                    String displayName = user.getDisplayName();
                    if (displayName == null || displayName.isEmpty()) {
                        String email = user.getEmail();
                        displayName = (email != null) ? email.split("@")[0] : "User";
                    }
                    createUserProfile(displayName);
                } else {
                    Toast.makeText(getContext(), "Error loading profile: " + error,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void createUserProfile(String name) {
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }

        firebaseManager.createUserProfile(name, new FirebaseManager.OnCompleteCallback() {
            @Override
            public void onSuccess() {
                loadUserProfile();
                Toast.makeText(getContext(), "Welcome to Tripzy!", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(String error) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                Toast.makeText(getContext(), "Error creating profile: " + error,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateUI(UserProfile profile) {
        if (profile == null) {
            Log.e(TAG, "Profile is null in updateUI");
            return;
        }

        String userName = profile.getName();
        if (userName == null || userName.trim().isEmpty()) {
            userName = "User";
        }
        if (tvUserName != null) {
            tvUserName.setText(userName);
        }

        if (tvUserEmail != null && profile.getEmail() != null) {
            tvUserEmail.setText(profile.getEmail());
        }

        if (tvJoinDate != null) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
                String joinDate = sdf.format(new Date(profile.getCreatedAt()));
                tvJoinDate.setText("Joined " + joinDate);
            } catch (Exception e) {
                Log.e(TAG, "Error formatting date: " + e.getMessage());
                tvJoinDate.setText("Joined recently");
            }
        }

        if (tvLastLocation != null) {
            String lastLocation = profile.getLastSearchedLocation();
            if (lastLocation != null && !lastLocation.isEmpty()) {
                String displayLocation = lastLocation.length() > 50
                        ? lastLocation.substring(0, 47) + "..."
                        : lastLocation;
                tvLastLocation.setText("📍 " + displayLocation);
                tvLastLocation.setVisibility(View.VISIBLE);
            } else {
                tvLastLocation.setVisibility(View.GONE);
            }
        }

        String profilePicUrl = profile.getProfilePicture();
        if (profilePicUrl != null && !profilePicUrl.isEmpty()) {
            if (tvInitials != null) {
                tvInitials.setVisibility(View.GONE);
            }
            if (ivProfilePicture != null) {
                ivProfilePicture.setVisibility(View.VISIBLE);

                Glide.with(this)
                        .load(profilePicUrl)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .error(android.R.drawable.ic_menu_gallery)
                        .into(ivProfilePicture);
            }
        } else {
            if (ivProfilePicture != null) {
                ivProfilePicture.setVisibility(View.GONE);
            }
            if (tvInitials != null) {
                tvInitials.setVisibility(View.VISIBLE);
                setInitialsView(userName);
            }
        }
    }

    private void setInitialsView(String name) {
        if (name == null || name.trim().isEmpty()) {
            name = "User";
        }

        String initials = getInitials(name);

        if (tvInitials != null) {
            tvInitials.setText(initials);

            int colorIndex = Math.abs(name.hashCode()) % COLORS.length;
            int backgroundColor = COLORS[colorIndex];

            GradientDrawable drawable = new GradientDrawable();
            drawable.setShape(GradientDrawable.OVAL);
            drawable.setColor(backgroundColor);
            tvInitials.setBackground(drawable);
        }
    }

    private String getInitials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "U";
        }

        name = name.trim();
        String[] parts = name.split("\\s+");

        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        } else {
            return (parts[0].charAt(0) + "" + parts[parts.length - 1].charAt(0)).toUpperCase();
        }
    }

    private void loadStatistics() {
        // Load favorites count from Firebase
        firebaseManager.getFavoritesCount(count -> {
            if (tvFavoritesCount != null) {
                tvFavoritesCount.setText(String.valueOf(count));
            }
        });

        // Load trips generated count from Firebase
        loadTripsGeneratedCount();
    }

    // ✅ FIXED: Load trips count from Firebase using user ID with better logging
    private void loadTripsGeneratedCount() {
        FirebaseUser currentUser = firebaseManager.getCurrentUser();
        if (currentUser == null) {
            Log.e(TAG, "No user logged in - cannot load trips count");
            if (tvTripsCount != null) {
                tvTripsCount.setText("0");
            }
            return;
        }

        String userId = currentUser.getUid();
        Log.d(TAG, "Loading trips count for userId: " + userId);

        // ✅ Query trips collection by userId
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("trips")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    int tripsCount = querySnapshot.getDocuments().size();
                    if (tvTripsCount != null) {
                        tvTripsCount.setText(String.valueOf(tripsCount));
                    }
                    Log.d(TAG, "✅ Successfully loaded trips count: " + tripsCount + " trips for user " + userId);

                    // ✅ Log trip details for debugging
                    if (tripsCount == 0) {
                        Log.w(TAG, "⚠️ No trips found! Either:");
                        Log.w(TAG, "1. User hasn't generated any trips yet, OR");
                        Log.w(TAG, "2. Old trips were saved without userId field");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Error loading trips count: " + e.getMessage());
                    if (tvTripsCount != null) {
                        tvTripsCount.setText("0");
                    }
                });
    }


    // ✅ NEW: Load Trending Destinations from Firebase
    private void loadTrendingDestinations() {
        if (trendingContainer == null) return;

        destinationTracker.getTrendingDestinations(5, new DestinationTracker.TrendingCallback() {
            @Override
            public void onSuccess(List<Map.Entry<String, Long>> trending) {
                if (trending.isEmpty()) {
                    trendingContainer.setVisibility(View.GONE);
                    return;
                }

                trendingContainer.setVisibility(View.VISIBLE);
                trendingContainer.removeAllViews();

                for (Map.Entry<String, Long> entry : trending) {
                    CardView card = createTrendingCard(entry.getKey(), entry.getValue().intValue());
                    trendingContainer.addView(card);
                }
            }

            @Override
            public void onFailure(String error) {
                Log.e(TAG, "Error loading trending: " + error);
                trendingContainer.setVisibility(View.GONE);
            }
        });
    }

    private CardView createTrendingCard(String destination, int count) {
        CardView card = new CardView(requireContext());
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, 16);
        card.setLayoutParams(cardParams);
        card.setRadius(12);
        card.setCardElevation(4);
        card.setCardBackgroundColor(0xFFFFF3E0);

        LinearLayout content = new LinearLayout(requireContext());
        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setPadding(32, 24, 32, 24);
        content.setGravity(android.view.Gravity.CENTER_VERTICAL);

        // Destination name
        TextView tvDestination = new TextView(requireContext());
        tvDestination.setText("🌍 " + destination);
        tvDestination.setTextSize(16);
        tvDestination.setTextColor(0xFF333333);
        tvDestination.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1.0f
        );
        tvDestination.setLayoutParams(textParams);
        content.addView(tvDestination);

        // Count badge
        TextView tvCount = new TextView(requireContext());
        tvCount.setText(count + " trips");
        tvCount.setTextSize(14);
        tvCount.setTextColor(0xFFFF9800);
        tvCount.setTypeface(null, android.graphics.Typeface.BOLD);
        content.addView(tvCount);

        card.addView(content);
        return card;
    }

    // FIX PROFILE METHOD - Fixes email and join date
    private void fixProfile() {
        FirebaseUser user = firebaseManager.getCurrentUser();
        if (user == null) return;

        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }

        String email = user.getEmail();
        long createdAt = user.getMetadata().getCreationTimestamp();

        Map<String, Object> updates = new HashMap<>();
        updates.put("email", email);
        updates.put("createdAt", createdAt);

        firebaseManager.updateUserProfile(updates, new FirebaseManager.OnCompleteCallback() {
            @Override
            public void onSuccess() {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                Toast.makeText(getContext(), "Profile fixed! Refreshing...", Toast.LENGTH_SHORT).show();
                loadUserProfile();
            }

            @Override
            public void onFailure(String error) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                Toast.makeText(getContext(), "Failed to fix: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showProfilePictureOptions() {
        String[] options = {"Choose from Gallery", "Remove Picture"};

        new AlertDialog.Builder(requireContext())
                .setTitle("Profile Picture")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        openImagePicker();
                    } else {
                        removeProfilePicture();
                    }
                })
                .show();
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }

    private void uploadProfilePicture() {
        if (selectedImageUri == null) return;

        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }

        firebaseManager.uploadProfilePicture(selectedImageUri, new FirebaseManager.UploadCallback() {
            @Override
            public void onProgress(int progress) {
            }

            @Override
            public void onSuccess(String downloadUrl) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }

                if (tvInitials != null) {
                    tvInitials.setVisibility(View.GONE);
                }
                if (ivProfilePicture != null) {
                    ivProfilePicture.setVisibility(View.VISIBLE);

                    Glide.with(ProfileFragment.this)
                            .load(downloadUrl)
                            .diskCacheStrategy(DiskCacheStrategy.NONE)
                            .skipMemoryCache(true)
                            .into(ivProfilePicture);
                }

                Toast.makeText(getContext(), "Profile picture updated!", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(String error) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                Toast.makeText(getContext(), "Failed to upload: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void removeProfilePicture() {
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("profilePicture", "");

        firebaseManager.updateUserProfile(updates, new FirebaseManager.OnCompleteCallback() {
            @Override
            public void onSuccess() {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }

                if (ivProfilePicture != null) {
                    ivProfilePicture.setVisibility(View.GONE);
                }
                if (tvInitials != null && currentProfile != null) {
                    tvInitials.setVisibility(View.VISIBLE);
                    setInitialsView(currentProfile.getName());
                }

                Toast.makeText(getContext(), "Profile picture removed", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(String error) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                Toast.makeText(getContext(), "Failed to remove picture: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showEditProfileDialog() {
        if (currentProfile == null) {
            Toast.makeText(getContext(), "Please wait for profile to load", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Edit Profile");

        final android.widget.EditText input = new android.widget.EditText(requireContext());
        String currentName = currentProfile.getName();
        input.setText(currentName != null ? currentName : "");
        input.setHint("Enter your name");
        input.setPadding(50, 30, 50, 30);
        input.setSingleLine(true);

        input.setTextColor(Color.BLACK);
        input.setHintTextColor(Color.GRAY);
        input.setBackgroundColor(Color.WHITE);

        builder.setView(input);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty()) {
                updateProfileName(newName);
            } else {
                Toast.makeText(getContext(), "Name cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void updateProfileName(String newName) {
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("name", newName);

        firebaseManager.updateUserProfile(updates, new FirebaseManager.OnCompleteCallback() {
            @Override
            public void onSuccess() {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }

                if (tvUserName != null) {
                    tvUserName.setText(newName);
                }

                if (currentProfile != null) {
                    currentProfile.setName(newName);
                }

                if (tvInitials != null && tvInitials.getVisibility() == View.VISIBLE) {
                    setInitialsView(newName);
                }

                Toast.makeText(getContext(), "Profile updated!", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(String error) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                Toast.makeText(getContext(), "Failed to update: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showLogoutConfirmation() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> logout())
                .setNegativeButton("No", null)
                .show();
    }

    private void logout() {
        firebaseManager.signOut();

        Intent intent = new Intent(getActivity(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);

        if (getActivity() != null) {
            getActivity().finish();
        }
    }

    // ✅ UPDATED: Refresh stats every time user comes back to this tab
    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "ProfileFragment resumed - refreshing statistics");
        loadStatistics();
        loadTrendingDestinations();
    }
}
