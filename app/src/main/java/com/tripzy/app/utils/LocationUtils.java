package com.tripzy.app.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.model.LatLng;

public class LocationUtils {

    public interface LocationCallback {
        void onLocationReceived(LatLng location);
        void onLocationError(String error);
    }

    public static void getCurrentLocation(Context context, LocationCallback callback) {
        // Check if we have location permission
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            callback.onLocationError("Location permission not granted");
            return;
        }

        // Get user's current location using Google's FusedLocationProvider
        FusedLocationProviderClient fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(context);

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        LatLng latLng = new LatLng(location.getLatitude(), location.getLongitude());
                        callback.onLocationReceived(latLng);
                    } else {
                        callback.onLocationError("Unable to get current location");
                    }
                })
                .addOnFailureListener(e -> {
                    callback.onLocationError("Error getting location: " + e.getMessage());
                });
    }
}
