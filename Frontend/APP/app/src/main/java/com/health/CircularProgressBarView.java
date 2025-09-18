package com.health; // Make sure this matches your package name

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import java.util.Locale; // Import Locale for String.format

public class CircularProgressBarView extends View {

    private Paint backgroundPaint;
    private Paint progressPaint;
    private Paint textPaint;
    private RectF oval;

    private int progress = 0;
    private int max = 100;
    private int progressColor;
    private int backgroundColor;
    private float strokeWidth;
    private int textColor;
    private float textSize;

    public CircularProgressBarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(attrs);
    }

    public CircularProgressBarView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(attrs);
    }

    private void init(AttributeSet attrs) {
        // Default values
        progressColor = Color.BLUE;
        backgroundColor = Color.GRAY;
        strokeWidth = dpToPx(10); // Default 10dp
        textColor = Color.BLACK;
        textSize = spToPx(18); // Default 18sp

        // Load custom attributes from XML
        if (attrs != null) {
            TypedArray a = getContext().obtainStyledAttributes(attrs, R.styleable.CircularProgressBarView);
            progressColor = a.getColor(R.styleable.CircularProgressBarView_progressColor, progressColor);
            backgroundColor = a.getColor(R.styleable.CircularProgressBarView_backgroundColor, backgroundColor);
            strokeWidth = a.getDimension(R.styleable.CircularProgressBarView_strokeWidth, strokeWidth);
            textColor = a.getColor(R.styleable.CircularProgressBarView_textColor, textColor);
            textSize = a.getDimension(R.styleable.CircularProgressBarView_textSize, textSize);
            a.recycle();
        }

        backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        backgroundPaint.setColor(backgroundColor);
        backgroundPaint.setStyle(Paint.Style.STROKE);
        backgroundPaint.setStrokeWidth(strokeWidth);

        progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        progressPaint.setColor(progressColor);
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokeWidth);
        progressPaint.setStrokeCap(Paint.Cap.ROUND); // Rounded ends for progress arc

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(textColor);
        textPaint.setTextSize(textSize);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true); // Make text bold

        oval = new RectF();
    }

    // Convert dp to pixels
    private float dpToPx(int dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    // Convert sp to pixels
    private float spToPx(int sp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int centerX = getWidth() / 2;
        int centerY = getHeight() / 2;
        float radius = Math.min(centerX, centerY) - strokeWidth / 2; // Adjust radius for stroke width

        // Define the bounds of the oval for the arcs
        oval.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius);

        // Draw background circle
        canvas.drawCircle(centerX, centerY, radius, backgroundPaint);

        // Draw progress arc
        float angle = 360 * ((float) progress / max);
        canvas.drawArc(oval, -90, angle, false, progressPaint); // Start at top (-90 degrees)

        // Draw progress text (percentage)
        String progressText = String.format(Locale.getDefault(), "%d%%", (int) ((float) progress / max * 100));
        // Center text vertically
        Paint.FontMetrics fontMetrics = textPaint.getFontMetrics();
        float textY = centerY + (fontMetrics.bottom - fontMetrics.top) / 2 - fontMetrics.bottom;
        canvas.drawText(progressText, centerX, textY, textPaint);
    }

    // Setter for progress
    public void setProgress(int progress) {
        if (progress < 0) progress = 0;
        if (progress > max) progress = max; // Clamp progress to max
        this.progress = progress;
        invalidate(); // Redraw the view
    }

    // Setter for max value
    public void setMax(int max) {
        if (max <= 0) max = 1; // Max must be at least 1 to avoid division by zero
        this.max = max;
        if (progress > max) progress = max; // Adjust progress if it exceeds new max
        invalidate(); // Redraw the view
    }
}
