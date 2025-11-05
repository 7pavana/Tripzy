package com.tripzy.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.tripzy.app.models.ItineraryDay;
import com.tripzy.app.models.TripRequest;
import com.tripzy.app.tripplanner.GeminiAIPlanner;
import com.tripzy.app.tripplanner.ItineraryAdapter;
import com.tripzy.app.utils.TripHistoryManager;
import com.tripzy.app.utils.DestinationTracker;
import com.tripzy.app.utils.FirebaseManager;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TripFragment extends Fragment {

    private static final String TAG = "TripFragment";

    private EditText destinationInput, daysInput, budgetInput, interestsInput;
    private Button generateButton;
    private RecyclerView itineraryRecyclerView;
    private ProgressBar progressBar;
    private ItineraryAdapter adapter;
    private GeminiAIPlanner aiPlanner;

    private List<ItineraryDay> currentItinerary;
    private TripRequest currentTripRequest;

    // Trip History
    private TripHistoryManager historyManager;
    private DestinationTracker destinationTracker;
    private LinearLayout historyContainer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_trip, container, false);

        aiPlanner = new GeminiAIPlanner();
        historyManager = new TripHistoryManager(requireContext());
        destinationTracker = new DestinationTracker(requireContext());

        initializeViews(view);
        setupRecyclerView();
        setupGenerateButton();
        loadTripHistory();

        return view;
    }

    private void initializeViews(View view) {
        destinationInput = view.findViewById(R.id.destination_input);
        daysInput = view.findViewById(R.id.days_input);
        budgetInput = view.findViewById(R.id.budget_input);
        interestsInput = view.findViewById(R.id.interests_input);

        generateButton = view.findViewById(R.id.generate_button);
        itineraryRecyclerView = view.findViewById(R.id.itinerary_recyclerview);
        progressBar = view.findViewById(R.id.progress_bar);
        historyContainer = view.findViewById(R.id.history_container);
    }

    private void setupRecyclerView() {
        adapter = new ItineraryAdapter(new ArrayList<>());
        itineraryRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        itineraryRecyclerView.setAdapter(adapter);
    }

    private void setupGenerateButton() {
        generateButton.setOnClickListener(v -> generateItinerary());
    }

    private void generateItinerary() {
        String destination = destinationInput.getText().toString().trim();
        String daysStr = daysInput.getText().toString().trim();
        String budgetStr = budgetInput.getText().toString().trim();
        String interests = "";
        if (interestsInput != null) {
            interests = interestsInput.getText().toString().trim();
        }

        if (destination.isEmpty() || daysStr.isEmpty()) {
            Toast.makeText(getContext(), "Please enter destination and number of days", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            int days = Integer.parseInt(daysStr);

            if (days < 1 || days > 30) {
                Toast.makeText(getContext(), "Please enter days between 1 and 30", Toast.LENGTH_SHORT).show();
                return;
            }

            String budget = budgetStr.isEmpty() ? "Medium budget" : budgetStr;
            if (interests.isEmpty()) {
                interests = "General sightseeing and local experiences";
            }

            currentTripRequest = new TripRequest(destination, days, budget, interests);

            progressBar.setVisibility(View.VISIBLE);
            generateButton.setEnabled(false);
            generateButton.setText("Generating...");

            Toast.makeText(getContext(), "🤖 AI is planning your trip...", Toast.LENGTH_SHORT).show();

            aiPlanner.generateItinerary(currentTripRequest, new GeminiAIPlanner.TripPlannerCallback() {
                @Override
                public void onSuccess(List<ItineraryDay> itinerary) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            progressBar.setVisibility(View.GONE);
                            generateButton.setEnabled(true);
                            generateButton.setText("✨ GENERATE AI ITINERARY");

                            currentItinerary = itinerary;
                            adapter.updateData(itinerary);
                            itineraryRecyclerView.smoothScrollToPosition(0);

                            // ✅ FIXED: Save to Firebase history (this will automatically update ProfileFragment count)
                            historyManager.saveTrip(currentTripRequest, itinerary, new FirebaseManager.OnCompleteCallback() {
                                @Override
                                public void onSuccess() {
                                    Log.d(TAG, "Trip saved to Firebase - ProfileFragment will show updated count");
                                    loadTripHistory(); // Reload history
                                }

                                @Override
                                public void onFailure(String error) {
                                    Log.e(TAG, "Failed to save trip: " + error);
                                }
                            });

                            // ✅ Track destination in Firebase
                            destinationTracker.trackDestination(destination);

                            Toast.makeText(getContext(), "✅ Trip itinerary ready! " + itinerary.size() + " days planned", Toast.LENGTH_LONG).show();
                        });
                    }
                }

                @Override
                public void onError(String error) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            progressBar.setVisibility(View.GONE);
                            generateButton.setEnabled(true);
                            generateButton.setText("✨ GENERATE AI ITINERARY");

                            Toast.makeText(getContext(), "❌ Error: " + error, Toast.LENGTH_LONG).show();
                        });
                    }
                }
            });

        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "Please enter a valid number of days", Toast.LENGTH_SHORT).show();
        }
    }

    // ✅ REMOVED: incrementTripsGenerated() - We use Firebase count now, not SharedPreferences

    // ✅ Load trip history from Firebase
    private void loadTripHistory() {
        historyManager.getTripHistory(new TripHistoryManager.TripHistoryCallback() {
            @Override
            public void onSuccess(List<TripHistoryManager.SavedTrip> history) {
                if (history.isEmpty()) {
                    historyContainer.setVisibility(View.GONE);
                    return;
                }

                historyContainer.setVisibility(View.VISIBLE);
                historyContainer.removeAllViews();

                for (TripHistoryManager.SavedTrip savedTrip : history) {
                    CardView card = createHistoryCard(savedTrip);
                    historyContainer.addView(card);
                }
            }

            @Override
            public void onFailure(String error) {
                Log.e(TAG, "Error loading history: " + error);
                historyContainer.setVisibility(View.GONE);
            }
        });
    }

    // ✅ Create beautiful card layout
    private CardView createHistoryCard(TripHistoryManager.SavedTrip savedTrip) {
        // Inflate the new modern card layout
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        CardView card = (CardView) inflater.inflate(R.layout.item_recent_trip, historyContainer, false);

        // Find views in the inflated layout
        TextView tvDestination = card.findViewById(R.id.tvTripDestination);
        TextView tvInfo = card.findViewById(R.id.tvTripInfo);
        TextView tvDate = card.findViewById(R.id.tvGeneratedDate);
        Button btnLoad = card.findViewById(R.id.btnLoadTrip);
        Button btnDelete = card.findViewById(R.id.btnDeleteTrip);

        // Set the data
        tvDestination.setText(savedTrip.request.getDestination());
        tvInfo.setText(savedTrip.request.getDays() + " days • " + savedTrip.request.getBudget());

        // Format timestamp
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault());
        tvDate.setText("Generated: " + sdf.format(new Date(savedTrip.timestamp)));

        // Set button click listeners
        btnLoad.setOnClickListener(v -> loadSavedTrip(savedTrip));
        btnDelete.setOnClickListener(v -> confirmDeleteTrip(savedTrip));

        return card;
    }

    // Confirm delete dialog
    private void confirmDeleteTrip(TripHistoryManager.SavedTrip savedTrip) {
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("Delete Trip")
                .setMessage("Are you sure you want to delete this trip to " + savedTrip.request.getDestination() + "?")
                .setPositiveButton("Delete", (dialog, which) -> deleteTrip(savedTrip))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ✅ Delete trip from Firebase and decrement destination count
    private void deleteTrip(TripHistoryManager.SavedTrip savedTrip) {
        String destinationToDelete = savedTrip.request.getDestination();

        historyManager.deleteTrip(savedTrip.timestamp, new FirebaseManager.OnCompleteCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(getContext(), "Trip deleted!", Toast.LENGTH_SHORT).show();

                // ✅ Decrement trending destinations count
                decrementDestinationCount(destinationToDelete);

                // Refresh the list
                loadTripHistory();
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(getContext(), "Failed to delete: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ✅ Decrement destination tracking when trip is deleted
    private void decrementDestinationCount(String destination) {
        destinationTracker.decrementDestination(destination);
    }

    private void loadSavedTrip(TripHistoryManager.SavedTrip savedTrip) {
        // Populate inputs
        destinationInput.setText(savedTrip.request.getDestination());
        daysInput.setText(String.valueOf(savedTrip.request.getDays()));
        budgetInput.setText(savedTrip.request.getBudget());
        interestsInput.setText(savedTrip.request.getInterests());

        // Display itinerary
        currentItinerary = savedTrip.itinerary;
        currentTripRequest = savedTrip.request;
        adapter.updateData(savedTrip.itinerary);

        Toast.makeText(getContext(), "✅ Trip loaded!", Toast.LENGTH_SHORT).show();

        // Scroll to top
        itineraryRecyclerView.smoothScrollToPosition(0);
    }
}
