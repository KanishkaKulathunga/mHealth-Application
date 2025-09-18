package com.health;

import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.*;

public class CaloriesTrackerActivity extends AppCompatActivity {

    private CircularProgressBarView circularProgressBarCalories;
    private TextView textChartDetails, caloriesIntakeView;
    private Button btnDay, btnWeek, btnMonth, btnAddCalories;
    private LinearLayout barChartContainer;

    private DatabaseHelper dbHelper;
    private SharedPreferences sharedPreferences;
    private String loggedInUsername;

    private List<Integer> dayData = new ArrayList<>();
    private List<Integer> weekData = new ArrayList<>();
    private List<Integer> monthData = new ArrayList<>();
    private List<String> dayLabels = new ArrayList<>();
    private List<String> weekLabels = new ArrayList<>();
    private List<String> monthLabels = new ArrayList<>();

    private int screenWidth, maxChartValue = 2500; // Daily calorie target

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calories_tracker);

        dbHelper = new DatabaseHelper(this);
        sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        loggedInUsername = sharedPreferences.getString("loggedInUsername", null);

        circularProgressBarCalories = findViewById(R.id.circularProgressBarCalories);
        caloriesIntakeView = findViewById(R.id.textTotalIntake);
        btnDay = findViewById(R.id.btnDay);
        btnWeek = findViewById(R.id.btnWeek);
        btnMonth = findViewById(R.id.btnMonth);
        btnAddCalories = findViewById(R.id.btnAddCalories);
        barChartContainer = findViewById(R.id.barChartContainer);

        DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        screenWidth = displayMetrics.widthPixels;

        fetchCaloriesDataFromDB();

        btnDay.setOnClickListener(v -> selectChartPeriodAndTap("Day"));
        btnWeek.setOnClickListener(v -> selectChartPeriodAndTap("Week"));
        btnMonth.setOnClickListener(v -> selectChartPeriodAndTap("Month"));
        btnAddCalories.setOnClickListener(v -> showAddCaloriesPopup());

        selectChartPeriodAndTap("Day");

        findViewById(R.id.btnQuickAdd100).setOnClickListener(v -> quickAddCalories(100));
        findViewById(R.id.btnQuickAdd250).setOnClickListener(v -> quickAddCalories(250));
        findViewById(R.id.btnQuickAdd500).setOnClickListener(v -> quickAddCalories(500));
    }

    private void fetchCaloriesDataFromDB() {
        dayData = dbHelper.getTodayCaloriesReport(loggedInUsername);
        dayLabels.clear();
        for (int i = 0; i < 24; i++) {
            dayLabels.add(String.format(Locale.getDefault(), "%02d", i));
        }

        weekData.clear();
        weekLabels.clear();
        for (ReportEntry entry : dbHelper.getWeekCaloriesReport(loggedInUsername)) {
            weekData.add(entry.getSteps()); // 'steps' reused for calories in ReportEntry
            weekLabels.add(entry.getLabel());
        }

        monthData.clear();
        monthLabels.clear();
        for (ReportEntry entry : dbHelper.getMonthCaloriesReport(loggedInUsername)) {
            monthData.add(entry.getSteps());
            String date = entry.getLabel();
            monthLabels.add(date.length() >= 6 ? date.substring(4) : date);
        }

        int todayCalories = dbHelper.getCaloriesForToday(loggedInUsername);
        caloriesIntakeView.setText(todayCalories + " kcal");
        circularProgressBarCalories.setMax(maxChartValue);
        circularProgressBarCalories.setProgress(todayCalories);
    }

    private void selectChartPeriodAndTap(String period) {
        btnDay.setSelected(false);
        btnWeek.setSelected(false);
        btnMonth.setSelected(false);

        List<Integer> selectedData = new ArrayList<>();
        List<String> labelList = new ArrayList<>();
        maxChartValue = 2500;

        switch (period) {
            case "Day":
                btnDay.setSelected(true);
                selectedData = dayData;
                labelList = dayLabels;
                break;
            case "Week":
                btnWeek.setSelected(true);
                selectedData = weekData;
                labelList = weekLabels;
                break;
            case "Month":
                btnMonth.setSelected(true);
                selectedData = monthData;
                labelList = monthLabels;
                break;
        }

        int total = 0;
        for (int cal : selectedData) total += cal;
        caloriesIntakeView.setText(total + " kcal");
        circularProgressBarCalories.setProgress(total);

        List<Integer> finalSelectedData = selectedData;
        List<String> finalLabels = labelList;
        barChartContainer.post(() -> {
            displayBarChart(finalSelectedData, finalLabels);
        });
    }

    private void displayBarChart(List<Integer> data, List<String> labels) {
        barChartContainer.removeAllViews();
        int spacing = dpToPx(4);
        int barCount = data.size();
        int availableWidth = screenWidth - spacing * (barCount + 1);
        int barWidth = Math.max(dpToPx(12), availableWidth / barCount);

        int max = Math.max(Collections.max(data), 1000);

        for (int i = 0; i < barCount; i++) {
            int value = data.get(i);
            String label = labels.get(i);

            LinearLayout barGroup = new LinearLayout(this);
            LinearLayout.LayoutParams groupParams = new LinearLayout.LayoutParams(
                    barWidth,
                    LinearLayout.LayoutParams.MATCH_PARENT
            );
            groupParams.leftMargin = spacing;
            barGroup.setLayoutParams(groupParams);
            barGroup.setOrientation(LinearLayout.VERTICAL);
            barGroup.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);

            int barHeight = (int) ((value / (float) max) * dpToPx(160));
            if (barHeight < dpToPx(5) && value > 0) barHeight = dpToPx(5);

            View bar = new View(this);
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    barHeight
            );
            bar.setLayoutParams(barParams);
            GradientDrawable drawable = new GradientDrawable();
            drawable.setColor(ContextCompat.getColor(this, R.color.bar_chart_color));
            drawable.setCornerRadii(new float[]{dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8), 0, 0, 0, 0});
            bar.setBackground(drawable);

            bar.setOnClickListener(v -> {
                circularProgressBarCalories.setProgress(value);
            });

            TextView barLabel = new TextView(this);
            barLabel.setText(label);
            barLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            barLabel.setTextColor(ContextCompat.getColor(this, R.color.bar_chart_label_color));
            barLabel.setGravity(Gravity.CENTER);

            barGroup.addView(bar);
            barGroup.addView(barLabel);
            barChartContainer.addView(barGroup);
        }
    }

    private void showAddCaloriesPopup() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_add_calories);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.9),
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }

        EditText inputAmount = dialog.findViewById(R.id.inputAmount);
        Button btnPickTime = dialog.findViewById(R.id.btnPickTime);
        TextView selectedTime = dialog.findViewById(R.id.selectedTime);
        Button btnAdd = dialog.findViewById(R.id.btnAdd);
        Button btnCancel = dialog.findViewById(R.id.btnCancel);

        final Calendar selectedCal = Calendar.getInstance();
        selectedTime.setText(String.format(Locale.getDefault(), "%02d:%02d",
                selectedCal.get(Calendar.HOUR_OF_DAY), selectedCal.get(Calendar.MINUTE)));

        btnPickTime.setOnClickListener(v -> {
            int hour = selectedCal.get(Calendar.HOUR_OF_DAY);
            int minute = selectedCal.get(Calendar.MINUTE);
            new TimePickerDialog(this, (view, hourOfDay, minute1) -> {
                selectedCal.set(Calendar.HOUR_OF_DAY, hourOfDay);
                selectedCal.set(Calendar.MINUTE, minute1);
                selectedTime.setText(String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute1));
            }, hour, minute, true).show();
        });

        btnAdd.setOnClickListener(v -> {
            String input = inputAmount.getText().toString().trim();
            if (!input.isEmpty()) {
                int cal = Integer.parseInt(input);
                dbHelper.insertCalories(loggedInUsername, cal, selectedCal.getTime());
                fetchCaloriesDataFromDB();
                selectChartPeriodAndTap("Day");
            }
            dialog.dismiss();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void quickAddCalories(int amount) {
        Calendar now = Calendar.getInstance();
        dbHelper.insertCalories(loggedInUsername, amount, now.getTime());
        fetchCaloriesDataFromDB();
        selectChartPeriodAndTap("Day");
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }
}
