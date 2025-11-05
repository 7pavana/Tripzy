package com.tripzy.app;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.tripzy.app.discover.PlaceDetailsActivity;
import com.tripzy.app.discover.PlacesAdapter;
import com.tripzy.app.models.Place;
import com.tripzy.app.utils.FirebaseManager;
import java.util.ArrayList;
import java.util.List;

public class FavoritesFragment extends Fragment {

    private static final String TAG = "FavoritesFragment";

    private RecyclerView recyclerView;
    private PlacesAdapter adapter;
    private List<Place> favoritesList;
    private FirebaseManager firebaseManager;
    private TextView emptyView;
    private LinearLayout emptyStateContainer;
    private ProgressBar progressBar;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_favorites, container, false);

        firebaseManager = FirebaseManager.getInstance();

        initializeViews(view);
        setupEmptyStateClickListener();
        loadFavoritesFromFirebase();

        return view;
    }

    private void initializeViews(View view) {
        recyclerView = view.findViewById(R.id.favorites_recyclerview);
        emptyView = view.findViewById(R.id.empty_favorites_text);
        emptyStateContainer = view.findViewById(R.id.empty_favorites_container);
        progressBar = view.findViewById(R.id.progressBar);

        favoritesList = new ArrayList<>();
        adapter = new PlacesAdapter(favoritesList, this::onPlaceClicked, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);
    }

    private void setupEmptyStateClickListener() {
        // Make the entire empty state container clickable to navigate to Discover tab
        if (emptyStateContainer != null) {
            emptyStateContainer.setClickable(true);
            emptyStateContainer.setOnClickListener(v -> {
                Log.d(TAG, "Empty state clicked - navigating to Discover tab");
                navigateToDiscoverTab();
            });
        }
    }

    private void loadFavoritesFromFirebase() {
        // Show loading spinner
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }
        recyclerView.setVisibility(View.GONE);
        if (emptyStateContainer != null) {
            emptyStateContainer.setVisibility(View.GONE);
        }

        firebaseManager.getAllFavorites(new FirebaseManager.FavoritesCallback() {
            @Override
            public void onSuccess(List<Place> favorites) {
                // Hide loading spinner
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }

                favoritesList.clear();
                favoritesList.addAll(favorites);
                adapter.notifyDataSetChanged();

                // Update empty state visibility
                updateEmptyState();

                Log.d(TAG, "Successfully loaded " + favorites.size() + " favorites");
            }

            @Override
            public void onFailure(String error) {
                // Hide loading spinner
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }

                // Show empty state
                updateEmptyState();

                Toast.makeText(getContext(), "Error loading favorites: " + error, Toast.LENGTH_SHORT).show();
                Log.e(TAG, "Failed to load favorites: " + error);
            }
        });
    }

    private void updateEmptyState() {
        if (favoritesList.isEmpty()) {
            // Show empty state, hide RecyclerView
            recyclerView.setVisibility(View.GONE);
            if (emptyStateContainer != null) {
                emptyStateContainer.setVisibility(View.VISIBLE);
            }
            Log.d(TAG, "Showing empty state - no favorites found");
        } else {
            // Show RecyclerView, hide empty state
            recyclerView.setVisibility(View.VISIBLE);
            if (emptyStateContainer != null) {
                emptyStateContainer.setVisibility(View.GONE);
            }
            Log.d(TAG, "Showing " + favoritesList.size() + " favorites in RecyclerView");
        }
    }

    private void navigateToDiscoverTab() {
        // Navigate to Discover tab using the correct IDs from your project
        if (getActivity() != null) {
            try {
                // Your BottomNavigationView ID is: nav_view
                BottomNavigationView bottomNav = getActivity().findViewById(R.id.nav_view);

                if (bottomNav != null) {
                    // Your Discover tab ID is: navigation_discover
                    bottomNav.setSelectedItemId(R.id.navigation_discover);
                    Log.d(TAG, "Successfully navigated to Discover tab");
                } else {
                    Log.e(TAG, "BottomNavigationView not found");
                    Toast.makeText(getContext(), "Navigation error", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error navigating to Discover tab: " + e.getMessage());
                Toast.makeText(getContext(), "Unable to navigate", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void onPlaceClicked(Place place) {
        PlaceDetailsActivity.start(getContext(), place);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Reload favorites from Firebase when fragment becomes visible
        Log.d(TAG, "Fragment resumed - reloading favorites");
        loadFavoritesFromFirebase();
    }
}
