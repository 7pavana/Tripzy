package com.tripzy.app.tripplanner;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.tripzy.app.R;
import com.tripzy.app.models.ItineraryDay;
import com.tripzy.app.models.ItineraryItem;
import java.util.List;

public class ItineraryAdapter extends RecyclerView.Adapter<ItineraryAdapter.DayViewHolder> {

    private List<ItineraryDay> days;
    private int expandedPosition = -1;

    public ItineraryAdapter(List<ItineraryDay> days) {
        this.days = days;
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_itinerary_day, parent, false);
        return new DayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        ItineraryDay day = days.get(position);

        final boolean isExpanded = position == expandedPosition;

        holder.bind(day, position, isExpanded);

        holder.dayHeader.setOnClickListener(v -> {
            int previousExpandedPosition = expandedPosition;

            int currentPosition = holder.getBindingAdapterPosition();
            if (currentPosition == RecyclerView.NO_POSITION) return;

            if (isExpanded) {
                expandedPosition = -1;
            } else {
                expandedPosition = currentPosition;
            }

            if (previousExpandedPosition != -1) {
                notifyItemChanged(previousExpandedPosition);
            }
            notifyItemChanged(currentPosition);
        });
    }

    @Override
    public int getItemCount() {
        return days != null ? days.size() : 0;
    }

    public void updateData(List<ItineraryDay> newDays) {
        this.days = newDays;
        expandedPosition = -1;
        notifyDataSetChanged();
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        LinearLayout dayHeader;
        TextView dayBadge;
        TextView dayTitle;
        TextView activitiesText;
        TextView costText;
        ImageView expandIcon;
        LinearLayout activitiesContainer;

        DayViewHolder(View itemView) {
            super(itemView);
            dayHeader = itemView.findViewById(R.id.day_header);
            dayBadge = itemView.findViewById(R.id.day_badge);
            dayTitle = itemView.findViewById(R.id.day_title);
            activitiesText = itemView.findViewById(R.id.activities_text);
            costText = itemView.findViewById(R.id.cost_text);
            expandIcon = itemView.findViewById(R.id.expand_icon);
            activitiesContainer = itemView.findViewById(R.id.activities_container);
        }

        void bind(ItineraryDay day, int dayNumber, boolean isExpanded) {
            // Set day badge - Changed format to just "Day 1"
            dayBadge.setText("Day " + (dayNumber + 1));

            dayTitle.setText(day.getTitle());

            int itemCount = day.getItems() != null ? day.getItems().size() : 0;
            activitiesText.setText(itemCount + " activities planned");

            // ✅ CHANGED: Dollar to Rupee symbol
            costText.setText("Estimated cost: ₹" + String.format("%.2f", day.getTotalCost()));

            activitiesContainer.setVisibility(isExpanded ? View.VISIBLE : View.GONE);

            float rotation = isExpanded ? 180f : 0f;
            expandIcon.animate()
                    .rotation(rotation)
                    .setDuration(300)
                    .start();

            if (isExpanded && day.getItems() != null && !day.getItems().isEmpty()) {
                displayActivities(day);
            }
        }

        // ✅ UPDATED: Display proper activity details with rupee symbol
        void displayActivities(ItineraryDay day) {
            activitiesContainer.removeAllViews();

            TextView activitiesTextView = new TextView(itemView.getContext());
            activitiesTextView.setTextSize(14);
            activitiesTextView.setTextColor(0xFF333333);
            activitiesTextView.setPadding(0, 16, 0, 0);
            activitiesTextView.setLineSpacing(8, 1);

            StringBuilder activitiesStr = new StringBuilder();
            List<ItineraryItem> items = day.getItems();

            for (int i = 0; i < items.size(); i++) {
                ItineraryItem item = items.get(i);

                // Display time if available
                if (item.getTime() != null && !item.getTime().isEmpty() && !item.getTime().equals("TBD")) {
                    activitiesStr.append(item.getTime()).append(" - ");
                }

                // Display the activity NAME
                if (item.getName() != null && !item.getName().isEmpty()) {
                    activitiesStr.append(item.getName());
                } else {
                    activitiesStr.append("Activity ").append(i + 1);
                }

                // Add duration if available
                if (item.getDuration() != null && !item.getDuration().isEmpty() && !item.getDuration().equals("TBD")) {
                    activitiesStr.append(" (").append(item.getDuration()).append(")");
                }

                // Add cost if available - RUPEE SYMBOL
                if (item.getEstimatedCost() > 0) {
                    activitiesStr.append("\n   Cost: ₹").append(String.format("%.0f", item.getEstimatedCost()));
                }

                // Add description if available
                if (item.getDescription() != null && !item.getDescription().isEmpty()) {
                    activitiesStr.append("\n   ").append(item.getDescription());
                }

                if (i < items.size() - 1) {
                    activitiesStr.append("\n\n");
                }
            }

            activitiesTextView.setText(activitiesStr.toString());
            activitiesContainer.addView(activitiesTextView);
        }
    }
}
