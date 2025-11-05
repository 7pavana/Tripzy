package com.tripzy.app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import com.tripzy.app.models.Place;
import java.util.List;

public class RestaurantAdapter extends RecyclerView.Adapter<RestaurantAdapter.RestaurantViewHolder> {

    private List<Place> restaurantList;
    private Context context;

    public RestaurantAdapter(List<Place> restaurantList, Context context) {
        this.restaurantList = restaurantList;
        this.context = context;
    }

    @NonNull
    @Override
    public RestaurantViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_restaurant, parent, false);
        return new RestaurantViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RestaurantViewHolder holder, int position) {
        Place restaurant = restaurantList.get(position);

        holder.nameTextView.setText(restaurant.getName());
        holder.addressTextView.setText(restaurant.getAddress());
        holder.ratingBar.setRating(restaurant.getRating());
        holder.ratingTextView.setText(String.valueOf(restaurant.getRating()));
        holder.priceLevelTextView.setText(restaurant.getPriceLevel());
        holder.categoryTextView.setText(restaurant.getCategory());

        // Set click listener for the card
        holder.cardView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // TODO: Open restaurant details
                // For now, just show a toast
                android.widget.Toast.makeText(context,
                        "Clicked on " + restaurant.getName(),
                        android.widget.Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return restaurantList.size();
    }

    public static class RestaurantViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        TextView nameTextView;
        TextView addressTextView;
        RatingBar ratingBar;
        TextView ratingTextView;
        TextView priceLevelTextView;
        TextView categoryTextView;

        public RestaurantViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.restaurant_card);
            nameTextView = itemView.findViewById(R.id.restaurant_name);
            addressTextView = itemView.findViewById(R.id.restaurant_address);
            ratingBar = itemView.findViewById(R.id.restaurant_rating_bar);
            ratingTextView = itemView.findViewById(R.id.restaurant_rating_text);
            priceLevelTextView = itemView.findViewById(R.id.restaurant_price_level);
            categoryTextView = itemView.findViewById(R.id.restaurant_category);
        }
    }
}
