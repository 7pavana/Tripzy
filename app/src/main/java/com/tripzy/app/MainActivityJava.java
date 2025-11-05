package com.tripzy.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.FrameLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.tripzy.app.auth.LoginActivity;

public class MainActivityJava extends AppCompatActivity {

    private FrameLayout contentFrame;
    private BottomNavigationView bottomNav;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // CRITICAL: Initialize Firebase BEFORE using any Firebase services
        try {
            FirebaseApp.initializeApp(this);
        } catch (Exception e) {
            // Firebase already initialized (this is fine)
        }

        // Firebase Authentication Check - MOVED AFTER INITIALIZATION
        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            // User not signed in, redirect to LoginActivity
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        // Hide the ActionBar/Toolbar title - PRESERVED
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        contentFrame = findViewById(R.id.nav_host_fragment);
        bottomNav = findViewById(R.id.nav_view);

        // 🔧 UPDATED: Set up navigation with NEW AI Trip Planner!
        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_discover) {
                loadFragment(new DiscoverFragment());
                return true;
            } else if (itemId == R.id.navigation_trip) {
                // 🚀 UPDATED: Use our new AI-powered TripPlannerFragment
                loadFragment(new TripFragment());

                return true;
            } else if (itemId == R.id.navigation_favorites) {
                loadFragment(new FavoritesFragment());
                return true;
            } else if (itemId == R.id.navigation_profile) {
                loadFragment(new ProfileFragment());
                return true;
            }
            return false;
        });

        // Load default fragment - beautiful DiscoverFragment! - PRESERVED
        loadFragment(new DiscoverFragment());
    }

    private void loadFragment(Fragment fragment) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.replace(R.id.nav_host_fragment, fragment);
        transaction.commit();
    }

    // NEW: Method to handle user logout (can be called from ProfileFragment)
    public void logoutUser() {
        mAuth.signOut();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
