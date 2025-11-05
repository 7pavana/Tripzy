package com.tripzy.app;

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.tripzy.app.discover.GooglePlacesManager;
import com.tripzy.app.discover.PlaceDetailsActivity;
import com.tripzy.app.discover.PlacesAdapter;
import com.tripzy.app.models.Place;
import com.tripzy.app.models.PlaceFilterOptions;
import com.tripzy.app.utils.Constants;
import com.tripzy.app.utils.FirebaseManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class DiscoverFragment extends Fragment implements GooglePlacesManager.PlacesCallback, OnMapReadyCallback {

    private static final int LOCATION_PERMISSION_REQUEST = 100;
    private static final String TAG = "DiscoverFragment";

    // Layout views
    private EditText searchEditText;
    private ImageButton filterButton;
    private ChipGroup filterChipGroup;
    private Chip chipAttractions, chipRestaurants, chipHotels, chipCafes, chipNearby;
    private RecyclerView placesRecyclerView;
    private MaterialCardView loadingCard;
    private LinearLayout emptyStateLayout;
    private FloatingActionButton mapViewFab;

    // Data
    private PlacesAdapter placesAdapter;
    private List<Place> placesList;
    private List<Place> originalPlacesList;

    // Google Map
    private GoogleMap googleMap;
    private boolean isMapView = false;
    private View mapContainer;
    private Map<Marker, Place> markerPlaceMap;

    // Location
    private GooglePlacesManager placesManager;
    private LatLng currentLocation = new LatLng(12.9716, 77.5946); // Default: Bengaluru
    private String currentCityName = "Bengaluru, India";
    private FusedLocationProviderClient fusedLocationClient;

    // Filter & Sort
    private PlaceFilterOptions filterOptions;
    private String currentPlaceType = "restaurant";

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_discover, container, false);

        placesManager = GooglePlacesManager.getInstance(requireContext());
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
        filterOptions = new PlaceFilterOptions();
        markerPlaceMap = new HashMap<>();

        initializeViews(view);
        setupRecyclerView();
        setupSearchFunctionality();
        setupFilterChips();
        setupMapFragment();

        requestLocationPermission();

        return view;
    }

    private void initializeViews(View view) {
        searchEditText = view.findViewById(R.id.searchEditText);
        filterButton = view.findViewById(R.id.filterButton);
        filterChipGroup = view.findViewById(R.id.filterChipGroup);
        chipAttractions = view.findViewById(R.id.chipAttractions);
        chipRestaurants = view.findViewById(R.id.chipRestaurants);
        chipHotels = view.findViewById(R.id.chipHotels);
        chipCafes = view.findViewById(R.id.chipCafes);
        chipNearby = view.findViewById(R.id.chipNearby);
        placesRecyclerView = view.findViewById(R.id.placesRecyclerView);
        ImageButton locationButton = view.findViewById(R.id.locationButton);
        locationButton.setOnClickListener(v -> showCitySearchDialog());

        loadingCard = view.findViewById(R.id.loadingCard);
        emptyStateLayout = view.findViewById(R.id.emptyStateLayout);
        mapViewFab = view.findViewById(R.id.mapViewFab);

        placesList = new ArrayList<>();
        originalPlacesList = new ArrayList<>();
        mapContainer = null; // ✅ FIXED: Initialize mapContainer

        filterButton.setOnClickListener(v -> showSortDialog());
        mapViewFab.setOnClickListener(v -> toggleMapView());

        // ✅ Long press search bar to change city
        searchEditText.setOnLongClickListener(v -> {
            showCitySearchDialog();
            return true;
        });
    }

    private void setupRecyclerView() {
        placesAdapter = new PlacesAdapter(placesList, this::onPlaceClicked, this);
        placesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        placesRecyclerView.setAdapter(placesAdapter);
    }

    private void setupSearchFunctionality() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 2) {
                    searchPlaces(s.toString());
                } else if (s.length() == 0) {
                    loadInitialPlaces();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupFilterChips() {
        chipRestaurants.setChecked(true);

        filterChipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                currentPlaceType = "";
                loadNearbyPlaces();
                return;
            }

            int checkedId = checkedIds.get(0);

            if (checkedId == R.id.chipAttractions) {
                currentPlaceType = "tourist_attraction";
                searchPlacesByType("tourist_attraction");
            } else if (checkedId == R.id.chipRestaurants) {
                currentPlaceType = "restaurant";
                searchPlacesByType("restaurant");
            } else if (checkedId == R.id.chipHotels) {
                currentPlaceType = "lodging";
                searchPlacesByType("lodging");
            } else if (checkedId == R.id.chipCafes) {
                currentPlaceType = "cafe";
                searchPlacesByType("cafe");
            } else if (checkedId == R.id.chipNearby) {
                currentPlaceType = "";
                loadNearbyPlaces();
            }
        });
    }

    // ✅ FIXED: Crash-proof map setup
    private void setupMapFragment() {
        // Don't initialize map on startup - only when user clicks FAB
        Log.d(TAG, "Map will be loaded when user clicks map button");
    }

    // ✅ Toggle between list and map view
    private void toggleMapView() {
        if (placesList.isEmpty()) {
            Toast.makeText(getContext(), "No places to show on map", Toast.LENGTH_SHORT).show();
            return;
        }

        // ✅ Initialize map on first click if needed
        if (googleMap == null) {
            Toast.makeText(getContext(), "🗺️ Loading map...", Toast.LENGTH_SHORT).show();
            initializeMap();
            return;
        }

        isMapView = !isMapView;

        if (isMapView) {
            placesRecyclerView.setVisibility(View.GONE);
            if (mapContainer != null) {
                mapContainer.setVisibility(View.VISIBLE);
            }
            mapViewFab.setImageResource(android.R.drawable.ic_menu_view);
            showAllPlacesOnMap();
            Toast.makeText(getContext(), "🗺️ Map View", Toast.LENGTH_SHORT).show();
        } else {
            placesRecyclerView.setVisibility(View.VISIBLE);
            if (mapContainer != null) {
                mapContainer.setVisibility(View.GONE);
            }
            mapViewFab.setImageResource(android.R.drawable.ic_dialog_map);
            Toast.makeText(getContext(), "📋 List View", Toast.LENGTH_SHORT).show();
        }
    }

    // ✅ NEW: Lazy load map
    private void initializeMap() {
        try {
            View rootView = getView();
            if (rootView != null) {
                mapContainer = rootView.findViewById(R.id.map);
            }

            SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                    .findFragmentById(R.id.map);

            if (mapFragment == null) {
                mapFragment = SupportMapFragment.newInstance();
                getChildFragmentManager().beginTransaction()
                        .replace(R.id.map, mapFragment)
                        .commitAllowingStateLoss();
            }

            mapFragment.getMapAsync(this);
            Toast.makeText(getContext(), "✅ Map initialized! Click again to view.", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "Map setup error: " + e.getMessage());
            Toast.makeText(getContext(), "❌ Map error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // ✅ Show all places on map with markers
    private void showAllPlacesOnMap() {
        if (googleMap == null || placesList.isEmpty()) return;

        googleMap.clear();
        markerPlaceMap.clear();

        LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();

        // Add user location marker
        MarkerOptions userMarker = new MarkerOptions()
                .position(currentLocation)
                .title("Your Location")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE));
        googleMap.addMarker(userMarker);
        boundsBuilder.include(currentLocation);

        // Add place markers
        for (Place place : placesList) {
            if (place.getLatLng() != null) {
                float markerColor = getMarkerColor(place.getCategory());

                MarkerOptions markerOptions = new MarkerOptions()
                        .position(place.getLatLng())
                        .title(place.getName())
                        .snippet(place.getCategory() + " • Rating: " + place.getRating())
                        .icon(BitmapDescriptorFactory.defaultMarker(markerColor));

                Marker marker = googleMap.addMarker(markerOptions);
                markerPlaceMap.put(marker, place);
                boundsBuilder.include(place.getLatLng());
            }
        }

        // Animate camera to show all markers
        try {
            LatLngBounds bounds = boundsBuilder.build();
            int padding = 150;
            googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding));
        } catch (Exception e) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 12));
        }

        // Set marker click listener
        googleMap.setOnMarkerClickListener(marker -> {
            Place place = markerPlaceMap.get(marker);
            if (place != null) {
                marker.showInfoWindow();
                Toast.makeText(getContext(), "Tap again to view details", Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });

        // Set info window click listener
        googleMap.setOnInfoWindowClickListener(marker -> {
            Place place = markerPlaceMap.get(marker);
            if (place != null) {
                onPlaceClicked(place);
            }
        });
    }

    // ✅ City search dialog
    private void showCitySearchDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("🌍 Change Location");

        final EditText input = new EditText(requireContext());
        input.setHint("Enter city name (e.g., Mumbai, Delhi)");
        input.setText(currentCityName);
        input.setPadding(50, 30, 50, 30);
        builder.setView(input);

        builder.setPositiveButton("Search", (dialog, which) -> {
            String cityName = input.getText().toString().trim();
            if (!cityName.isEmpty()) {
                searchCityLocation(cityName);
            }
        });

        builder.setNegativeButton("Cancel", null);

        builder.setNeutralButton("Use Current Location", (dialog, which) -> {
            getUserLocation();
        });

        builder.show();
    }

    // ✅ Search city and get coordinates
    private void searchCityLocation(String cityName) {
        showLoading(true);
        Toast.makeText(getContext(), "🔍 Searching " + cityName + "...", Toast.LENGTH_SHORT).show();

        String url = "https://maps.googleapis.com/maps/api/geocode/json?address=" +
                cityName.replace(" ", "+") + "&key=" + Constants.GOOGLE_MAPS_API_KEY;

        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder().url(url).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                requireActivity().runOnUiThread(() -> {
                    showLoading(false);
                    Toast.makeText(getContext(), "❌ Failed to find location", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Geocoding error", e);
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try {
                    String body = response.body().string();
                    JSONObject json = new JSONObject(body);
                    JSONArray results = json.getJSONArray("results");

                    if (results.length() > 0) {
                        JSONObject location = results.getJSONObject(0)
                                .getJSONObject("geometry")
                                .getJSONObject("location");

                        double lat = location.getDouble("lat");
                        double lng = location.getDouble("lng");
                        String formattedAddress = results.getJSONObject(0).getString("formatted_address");

                        requireActivity().runOnUiThread(() -> {
                            currentLocation = new LatLng(lat, lng);
                            currentCityName = formattedAddress;
                            searchEditText.setText("");
                            Toast.makeText(getContext(), "✅ Location: " + formattedAddress, Toast.LENGTH_LONG).show();
                            FirebaseManager.getInstance().updateLastSearchedLocation(formattedAddress);
                            loadInitialPlaces();
                        });
                    } else {
                        requireActivity().runOnUiThread(() -> {
                            showLoading(false);
                            Toast.makeText(getContext(), "❌ City not found. Try another name.", Toast.LENGTH_SHORT).show();
                        });
                    }
                } catch (Exception e) {
                    requireActivity().runOnUiThread(() -> {
                        showLoading(false);
                        Toast.makeText(getContext(), "Error parsing location", Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Parse error", e);
                    });
                }
            }
        });
    }

    private void showLoading(boolean show) {
        loadingCard.setVisibility(show ? View.VISIBLE : View.GONE);
        placesRecyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
        emptyStateLayout.setVisibility(View.GONE);
    }

    private void showEmptyState(boolean show) {
        emptyStateLayout.setVisibility(show ? View.VISIBLE : View.GONE);
        placesRecyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
        loadingCard.setVisibility(View.GONE);
    }

    private void requestLocationPermission() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST);
        } else {
            getUserLocation();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getUserLocation();
            } else {
                Toast.makeText(getContext(), "Location permission denied. Using default location.", Toast.LENGTH_SHORT).show();
                loadInitialPlaces();
            }
        }
    }

    private void getUserLocation() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {

            Toast.makeText(getContext(), "Getting your location...", Toast.LENGTH_SHORT).show();

            fusedLocationClient.getLastLocation().addOnSuccessListener(requireActivity(), location -> {
                if (location != null) {
                    currentLocation = new LatLng(location.getLatitude(), location.getLongitude());
                    getCityNameFromCoordinates(currentLocation);
                    Toast.makeText(getContext(), "✅ Using your current location", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "GPS Location: " + location.getLatitude() + ", " + location.getLongitude());
                    loadInitialPlaces();
                } else {
                    requestFreshLocation();
                }
            }).addOnFailureListener(e -> {
                Toast.makeText(getContext(), "Location error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e(TAG, "Location error", e);
                loadInitialPlaces();
            });
        }
    }

    private void requestFreshLocation() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            loadInitialPlaces();
            return;
        }

        Toast.makeText(getContext(), "Requesting fresh location...", Toast.LENGTH_SHORT).show();

        LocationRequest locationRequest = LocationRequest.create()
                .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY)
                .setInterval(5000)
                .setFastestInterval(2000)
                .setNumUpdates(1);

        LocationCallback locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult != null && locationResult.getLastLocation() != null) {
                    Location location = locationResult.getLastLocation();
                    currentLocation = new LatLng(location.getLatitude(), location.getLongitude());
                    getCityNameFromCoordinates(currentLocation);
                    Toast.makeText(getContext(), "Location found!", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "Fresh GPS Location: " + location.getLatitude() + ", " + location.getLongitude());
                    loadInitialPlaces();
                    fusedLocationClient.removeLocationUpdates(this);
                } else {
                    Toast.makeText(getContext(), "Could not get location. Using default.", Toast.LENGTH_SHORT).show();
                    loadInitialPlaces();
                }
            }
        };

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, requireActivity().getMainLooper());
    }

    private void getCityNameFromCoordinates(LatLng location) {
        String url = "https://maps.googleapis.com/maps/api/geocode/json?latlng=" +
                location.latitude + "," + location.longitude + "&key=" + Constants.GOOGLE_MAPS_API_KEY;

        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder().url(url).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "Reverse geocoding error", e);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try {
                    String body = response.body().string();
                    JSONObject json = new JSONObject(body);
                    JSONArray results = json.getJSONArray("results");

                    if (results.length() > 0) {
                        String formattedAddress = results.getJSONObject(0).getString("formatted_address");
                        requireActivity().runOnUiThread(() -> {
                            currentCityName = formattedAddress;
                            FirebaseManager.getInstance().updateLastSearchedLocation(formattedAddress);
                            Log.d(TAG, "Current city: " + formattedAddress);
                        });
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Parse error", e);
                }
            }
        });
    }

    private void showSortDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Sort Places By");

        String[] options = {"Distance", "Rating (High to Low)", "Price (Low to High)"};
        int currentSelection = 0;

        if (filterOptions.getSortBy().equals("rating")) currentSelection = 1;
        else if (filterOptions.getSortBy().equals("price")) currentSelection = 2;

        builder.setSingleChoiceItems(options, currentSelection, (dialog, which) -> {
            switch (which) {
                case 0:
                    filterOptions.setSortBy("distance");
                    break;
                case 1:
                    filterOptions.setSortBy("rating");
                    break;
                case 2:
                    filterOptions.setSortBy("price");
                    break;
            }
            applySort();
            Toast.makeText(getContext(), "✅ Sorted by " + options[which], Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void applySort() {
        List<Place> sorted = new ArrayList<>(placesList);
        String sortBy = filterOptions.getSortBy();

        if (sortBy.equals("rating")) {
            Collections.sort(sorted, (p1, p2) -> Float.compare(p2.getRating(), p1.getRating()));
        } else if (sortBy.equals("price")) {
            Collections.sort(sorted, (p1, p2) -> {
                int price1 = p1.getPriceLevelNumeric();
                int price2 = p2.getPriceLevelNumeric();
                return Integer.compare(price1, price2);
            });
        }

        placesList.clear();
        placesList.addAll(sorted);
        placesAdapter.notifyDataSetChanged();
    }

    private void loadInitialPlaces() {
        Log.d(TAG, "Loading places for location: " + currentLocation.latitude + ", " + currentLocation.longitude);
        showLoading(true);
        placesManager.searchNearbyPlaces(currentLocation, currentPlaceType.isEmpty() ? "restaurant" : currentPlaceType, 5000, this);
    }

    private void loadNearbyPlaces() {
        showLoading(true);
        placesManager.searchNearbyPlaces(currentLocation, "", 5000, this);
    }

    private void searchPlaces(String query) {
        showLoading(true);
        placesManager.searchPlacesByKeyword(currentLocation, query, 5000, this);
    }

    private void searchPlacesByType(String type) {
        showLoading(true);
        placesManager.searchNearbyPlaces(currentLocation, type, 5000, this);
    }

    private void onPlaceClicked(Place place) {
        PlaceDetailsActivity.start(getContext(), place);
    }

    @Override
    public void onSuccess(List<Place> places) {
        requireActivity().runOnUiThread(() -> {
            showLoading(false);

            for (Place place : places) {
                if (place.getLatLng() != null) {
                    float[] results = new float[1];
                    android.location.Location.distanceBetween(
                            currentLocation.latitude, currentLocation.longitude,
                            place.getLatLng().latitude, place.getLatLng().longitude,
                            results
                    );
                    place.setDistance(results[0] / 1000);
                } else {
                    place.setDistance(0f);
                }
            }

            originalPlacesList.clear();
            originalPlacesList.addAll(places);

            placesList.clear();
            placesList.addAll(places);
            placesAdapter.notifyDataSetChanged();

            if (places.isEmpty()) {
                showEmptyState(true);
            } else {
                showEmptyState(false);
                Log.d(TAG, "✅ Found " + places.size() + " places");
            }
        });
    }

    @Override
    public void onError(String error) {
        requireActivity().runOnUiThread(() -> {
            showLoading(false);
            showEmptyState(true);
            Toast.makeText(getContext(), "Error: " + error, Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Error: " + error);
        });
    }

    @Override
    public void onMapReady(GoogleMap map) {
        googleMap = map;

        if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            googleMap.setMyLocationEnabled(true);
        }

        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 12));
        Log.d(TAG, "✅ Map ready!");
    }

    public void showPlaceOnMap(Place place) {
        if (place == null || place.getLatLng() == null) {
            Toast.makeText(getContext(), "Location not available", Toast.LENGTH_SHORT).show();
            return;
        }

        if (googleMap != null) {
            showPlaceMarker(place);
        } else {
            Toast.makeText(getContext(), "Map not ready yet", Toast.LENGTH_SHORT).show();
        }
    }

    private void showPlaceMarker(Place place) {
        if (googleMap == null || place.getLatLng() == null) return;

        googleMap.clear();

        MarkerOptions placeMarker = new MarkerOptions()
                .position(place.getLatLng())
                .title(place.getName())
                .snippet(place.getAddress())
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED));

        googleMap.addMarker(placeMarker).showInfoWindow();

        MarkerOptions userMarker = new MarkerOptions()
                .position(currentLocation)
                .title("Your Location")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE));

        googleMap.addMarker(userMarker);

        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        builder.include(currentLocation);
        builder.include(place.getLatLng());
        LatLngBounds bounds = builder.build();

        int padding = 200;
        googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding));

        Toast.makeText(getContext(), "📍 Showing " + place.getName() + " on map", Toast.LENGTH_SHORT).show();
    }

    private float getMarkerColor(String category) {
        if (category == null) return BitmapDescriptorFactory.HUE_BLUE;
        switch (category.toLowerCase()) {
            case "restaurant": return BitmapDescriptorFactory.HUE_RED;
            case "tourist_attraction": return BitmapDescriptorFactory.HUE_MAGENTA;
            case "lodging": return BitmapDescriptorFactory.HUE_GREEN;
            case "cafe": return BitmapDescriptorFactory.HUE_ORANGE;
            default: return BitmapDescriptorFactory.HUE_BLUE;
        }
    }
}
