package com.health;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.Html;
import android.widget.ImageView;
import android.widget.TextView;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.Window;
import android.widget.Toast;

import androidx.annotation.NonNull;

public class FoodDetailsDialog extends Dialog {

    private FoodItem food;
    private Context context;

    public FoodDetailsDialog(@NonNull Context context, FoodItem food) {
        super(context);
        this.context = context;
        this.food = food;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_food_details);

        ImageView image = findViewById(R.id.dialogImageFood);
        TextView title = findViewById(R.id.dialogTextViewTitle);
        TextView ingredients = findViewById(R.id.dialogTextViewIngredients);
        TextView instructions = findViewById(R.id.dialogTextViewInstructions);

        title.setText(food.title);

        // Decode and set image
        if (food.image != null && !food.image.isEmpty()) {
            try {
                byte[] decodedString = Base64.decode(food.image, Base64.DEFAULT);
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                image.setImageBitmap(decodedByte);
            } catch (IllegalArgumentException e) {
                image.setImageResource(R.drawable.placeholder_food); // Fallback image
                Toast.makeText(context, "Failed to decode image.", Toast.LENGTH_SHORT).show();
            }
        } else {
            image.setImageResource(R.drawable.placeholder_food); // Fallback image
        }

        // Format and set ingredients
        String formattedIngredients = formatText(food.Cleaned_Ingredients, "Ingredients:");
        ingredients.setText(Html.fromHtml(formattedIngredients, Html.FROM_HTML_MODE_LEGACY));

        // Format and set instructions
        String formattedInstructions = formatText(food.Instructions, "Instructions:");
        instructions.setText(Html.fromHtml(formattedInstructions, Html.FROM_HTML_MODE_LEGACY));
    }

    private String formatText(String rawText, String header) {
        if (rawText == null || rawText.isEmpty()) {
            return "<b>" + header + "</b><br/>No details provided.";
        }

        StringBuilder htmlBuilder = new StringBuilder();
        htmlBuilder.append("<b>").append(header).append("</b><br/>");

        // The input for ingredients is a string representation of a list, e.g., "['item1', 'item2']"
        if (header.equals("Ingredients:")) {
            String cleaned = rawText.replace("[", "").replace("]", "").replace("'", "").trim();
            String[] items = cleaned.split(",");
            for (String item : items) {
                htmlBuilder.append("• ").append(item.trim()).append("<br/>");
            }
        } else {
            // The input for instructions is a single string with newlines
            htmlBuilder.append(rawText.replace("\n", "<br/>"));
        }
        return htmlBuilder.toString();
    }
}