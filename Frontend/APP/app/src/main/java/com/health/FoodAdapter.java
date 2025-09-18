package com.health;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class FoodAdapter extends RecyclerView.Adapter<FoodAdapter.FoodViewHolder> {

    private List<FoodItem> foodList;
    private Context context;

    public FoodAdapter(List<FoodItem> foodList, Context context) {
        this.foodList = foodList;
        this.context = context;
    }

    public void updateData(List<FoodItem> newFoodList) {
        this.foodList.clear();
        this.foodList.addAll(newFoodList);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FoodViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_food, parent, false);
        return new FoodViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FoodViewHolder holder, int position) {
        FoodItem food = foodList.get(position);
        holder.title.setText(food.title);

        // Decode Base64 image and load into ImageView
        if (food.image != null && !food.image.isEmpty()) {
            try {
                byte[] decodedString = Base64.decode(food.image, Base64.DEFAULT);
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                holder.image.setImageBitmap(decodedByte);
            } catch (IllegalArgumentException e) {
                holder.image.setImageResource(R.drawable.placeholder_food); // Fallback image
                Toast.makeText(context, "Failed to decode image.", Toast.LENGTH_SHORT).show();
            }
        } else {
            holder.image.setImageResource(R.drawable.placeholder_food); // Fallback image
        }

        holder.itemView.setOnClickListener(v -> {
            FoodDetailsDialog dialog = new FoodDetailsDialog(context, food);
            dialog.show();
        });
    }

    @Override
    public int getItemCount() {
        return foodList.size();
    }

    public static class FoodViewHolder extends RecyclerView.ViewHolder {
        ImageView image;
        TextView title;

        public FoodViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.imageViewFood);
            title = itemView.findViewById(R.id.textViewFoodName);
        }
    }
}