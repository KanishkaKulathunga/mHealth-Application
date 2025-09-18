package com.health;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.drawable.GradientDrawable;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StepsActivity extends AppCompatActivity {

    private CircularProgressBarView circularProgressBarTodaySteps;
    private TextView textBurntCalories, textDistance, textActiveTime;
    private Button btnDay, btnWeek, btnMonth;
    private LinearLayout barChartContainer;
    private TextView textChartDetails, stepsCountView;

    private DatabaseHelper dbHelper;
    private SharedPreferences sharedPreferences;
    private String loggedInUsername;

    private double userHeightCm = dbHelper.getHeight(loggedInUsername);
    private double avgStrideLengthM = userHeightCm * 0.413 / 100;
    private double caloriesPerStep = 0.04;

    private List<Integer> dayData = new ArrayList<>();
    private List<Integer> weekData = new ArrayList<>();
    private List<Integer> monthData = new ArrayList<>();
    private List<String> dayLabels = new ArrayList<>();
    private List<String> weekLabels = new ArrayList<>();
    private List<String> monthLabels = new ArrayList<>();

    private int screenWidth, maxChartValue=10000;

    private static final String TAG = "StepsActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_steps);

        dbHelper = new DatabaseHelper(this);
        sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        loggedInUsername = sharedPreferences.getString("loggedInUsername", null);

        circularProgressBarTodaySteps = findViewById(R.id.circularProgressBarTodaySteps);
        textBurntCalories = findViewById(R.id.textBurntCalories);
        textDistance = findViewById(R.id.textDistance);
        textActiveTime = findViewById(R.id.textActiveTime);
        btnDay = findViewById(R.id.btnDay);
        btnWeek = findViewById(R.id.btnWeek);
        btnMonth = findViewById(R.id.btnMonth);
        barChartContainer = findViewById(R.id.barChartContainer);
        textChartDetails = findViewById(R.id.textChartDetails);
        stepsCountView = findViewById(R.id.stepsCountView);

        DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        screenWidth = displayMetrics.widthPixels;

        fetchStepDataFromDB();

        btnDay.setOnClickListener(v -> selectChartPeriodAndTap("Day"));
        btnWeek.setOnClickListener(v -> selectChartPeriodAndTap("Week"));
        btnMonth.setOnClickListener(v -> selectChartPeriodAndTap("Month"));

        selectChartPeriodAndTap("Day");
    }

    private void fetchStepDataFromDB() {
        dayData = dbHelper.getTodayReport(loggedInUsername);
        dayLabels.clear();
        for (int i = 0; i < 24; i++) {
            dayLabels.add(String.format(Locale.getDefault(), "%02d", i));
        }

        weekData.clear();
        weekLabels.clear();
        for (ReportEntry entry : dbHelper.getWeekReport(loggedInUsername)) {
            weekData.add(entry.getSteps());
            weekLabels.add(entry.getLabel());
        }

        monthData.clear();
        monthLabels.clear();
        for (ReportEntry entry : dbHelper.getMonthReport(loggedInUsername)) {
            monthData.add(entry.getSteps());
            String date = entry.getLabel();
            if (date.length() >= 6) {
                monthLabels.add(date.substring(4));
            } else {
                monthLabels.add(date);
            }
        }

        int todaySteps = dbHelper.getStepsForToday(loggedInUsername);
        stepsCountView.setText(todaySteps + " Steps");

        double calories = todaySteps * caloriesPerStep;
        double distance = (todaySteps * avgStrideLengthM) / 1000.0;
        double activeTime = todaySteps * 0.7 / 100.0;

        circularProgressBarTodaySteps.setMax(maxChartValue);
        circularProgressBarTodaySteps.setProgress(todaySteps);
        textBurntCalories.setText(String.format(Locale.getDefault(), "%.1f kcal", calories));
        textDistance.setText(String.format(Locale.getDefault(), "%.2f km", distance));
        textActiveTime.setText(String.format(Locale.getDefault(), "%.0f min", activeTime));
    }

    private void selectChartPeriodAndTap(String period) {
        btnDay.setSelected(false);
        btnWeek.setSelected(false);
        btnMonth.setSelected(false);

        List<Integer> selectedData = new ArrayList<>();
        List<String> labelList = new ArrayList<>();
        maxChartValue = 10000;

        switch (period) {
            case "Day":
                btnDay.setSelected(true);
                selectedData = dayData;
                labelList = dayLabels;
                maxChartValue = 10000;
                break;
            case "Week":
                btnWeek.setSelected(true);
                selectedData = weekData;
                labelList = weekLabels;
                maxChartValue = 70000;
                break;
            case "Month":
                btnMonth.setSelected(true);
                selectedData = monthData;
                labelList = monthLabels;
                maxChartValue = 300000;
                break;
        }

        int totalSteps = 0;
        for (int steps : selectedData) {
            totalSteps += steps;
        }

        double calories = totalSteps * caloriesPerStep;
        double distance = (totalSteps * avgStrideLengthM) / 1000.0;
        double activeTime = totalSteps * 0.7 / 100.0;

        // Update top section with total
        circularProgressBarTodaySteps.setMax(maxChartValue);
        circularProgressBarTodaySteps.setProgress(totalSteps);
        stepsCountView.setText(totalSteps + " Steps");
        textBurntCalories.setText(String.format(Locale.getDefault(), "%.1f kcal", calories));
        textDistance.setText(String.format(Locale.getDefault(), "%.2f km", distance));
        textActiveTime.setText(String.format(Locale.getDefault(), "%.0f min", activeTime));

        List<Integer> finalSelectedData = selectedData;
        List<String> finalLabels = labelList;
        int finalMaxChartValue = maxChartValue;

        barChartContainer.post(() -> {
            displayBarChart(finalSelectedData, finalLabels, finalMaxChartValue);
        });
    }

    private void displayBarChart(List<Integer> data, List<String> labels, int maxChartValue) {
        barChartContainer.removeAllViews();

        final int MIN_SCALING_VALUE = 1000;  // Minimum reference steps to avoid exaggeration

        int maxSteps = 1;
        for (int steps : data) {
            if (steps > maxSteps) maxSteps = steps;
        }

        int scaleBase = Math.max(maxSteps, MIN_SCALING_VALUE);  // Scaling baseline

        int spacing = dpToPx(4);
        int barCount = data.size();
        int availableWidth = screenWidth - spacing * (barCount + 1);
        int barWidth = Math.max(dpToPx(12), availableWidth / barCount);

        for (int i = 0; i < barCount; i++) {
            int steps = data.get(i);
            String label = labels.get(i);
            double calories = steps * caloriesPerStep;
            double distance = (steps * avgStrideLengthM) / 1000.0;
            double activeTime = steps * 0.7 / 100.0;

            LinearLayout barGroup = new LinearLayout(this);
            LinearLayout.LayoutParams groupParams = new LinearLayout.LayoutParams(
                    barWidth,
                    LinearLayout.LayoutParams.MATCH_PARENT
            );
            groupParams.leftMargin = spacing;
            barGroup.setLayoutParams(groupParams);
            barGroup.setOrientation(LinearLayout.VERTICAL);
            barGroup.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);

            // Bar height relative to scaleBase
            int barHeight = (int) ((steps / (float) scaleBase) * dpToPx(160));
            if (barHeight < dpToPx(5) && steps > 0) barHeight = dpToPx(5);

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

            int finalI = i;
            bar.setOnClickListener(v -> {
                circularProgressBarTodaySteps.setMax(maxChartValue);
                circularProgressBarTodaySteps.setProgress(steps);
                textBurntCalories.setText(String.format(Locale.getDefault(), "%.1f kcal", calories));
                textDistance.setText(String.format(Locale.getDefault(), "%.2f km", distance));
                textActiveTime.setText(String.format(Locale.getDefault(), "%.0f min", activeTime));
                textChartDetails.setText(String.format(Locale.getDefault(), "%s Steps: %d", label, steps));
            });

            View xAxis = new View(this);
            LinearLayout.LayoutParams axisParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dpToPx(1)
            );
            axisParams.topMargin = dpToPx(2);
            xAxis.setLayoutParams(axisParams);
            xAxis.setBackgroundColor(ContextCompat.getColor(this, R.color.x_axis_color));

            TextView barLabel = new TextView(this);
            barLabel.setText(label);
            barLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            barLabel.setTextColor(ContextCompat.getColor(this, R.color.bar_chart_label_color));
            barLabel.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            labelParams.topMargin = dpToPx(4);
            barLabel.setLayoutParams(labelParams);

            barGroup.addView(bar);
            barGroup.addView(xAxis);
            barGroup.addView(barLabel);
            barChartContainer.addView(barGroup);
        }
    }


    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }
}