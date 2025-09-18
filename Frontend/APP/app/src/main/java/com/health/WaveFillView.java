package com.health;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;

public class WaveFillView extends View {

    private Paint circlePaint;
    private Paint wavePaint;
    private Paint textPaint;

    private float wavePhase = 0f;
    private float waveLevel = 0.5f; // 0.0 = empty, 1.0 = full

    private int waveColor = Color.parseColor("#4CAF50");
    private int circleColor = Color.WHITE;
    private int textColor = Color.BLACK;

    private float waveAmplitude = 20f;
    private float waveFrequency = 1.5f;
    private float waveSpeed = 0.05f;

    private ValueAnimator animator;

    public WaveFillView(Context context) {
        super(context);
        init();
    }

    public WaveFillView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();

        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.WaveFillView);

            waveColor = a.getColor(R.styleable.WaveFillView_waveColor, waveColor);
            circleColor = a.getColor(R.styleable.WaveFillView_waveBackgroundColor, circleColor);
            waveAmplitude = a.getDimension(R.styleable.WaveFillView_waveAmplitude, waveAmplitude);
            waveSpeed = a.getFloat(R.styleable.WaveFillView_waveSpeed, waveSpeed);

            wavePaint.setColor(waveColor);
            circlePaint.setColor(circleColor);

            a.recycle();
        }
    }

    public WaveFillView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        circlePaint.setColor(circleColor);
        circlePaint.setStyle(Paint.Style.FILL);

        wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        wavePaint.setColor(waveColor);
        wavePaint.setStyle(Paint.Style.FILL);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(textColor);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(48f);

        // Continuous animation
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(2000);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            wavePhase += waveSpeed;
            invalidate();
        });
        animator.start();
    }

    public void setPercentage(float percent) {
        waveLevel = Math.max(0f, Math.min(1f, percent / 100f));
        invalidate();
    }

    public void setWaveColor(int color) {
        waveColor = color;
        wavePaint.setColor(waveColor);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float width = getWidth();
        float height = getHeight();
        float radius = Math.min(width, height) / 2f - 10f;
        float centerX = width / 2f;
        float centerY = height / 2f;

        // Draw circle background
        canvas.drawCircle(centerX, centerY, radius, circlePaint);

        // Clip to circle
        canvas.save();
        Path circlePath = new Path();
        circlePath.addCircle(centerX, centerY, radius, Path.Direction.CCW);
        canvas.clipPath(circlePath);

        // Draw wave
        Path wavePath = new Path();
        float waveTop = centerY + radius - (2 * radius * waveLevel);

        wavePath.moveTo(0, waveTop);
        for (float x = 0; x <= width; x++) {
            float y = (float) (waveTop + waveAmplitude * Math.sin((x / width) * waveFrequency * 2 * Math.PI + wavePhase));
            wavePath.lineTo(x, y);
        }
        wavePath.lineTo(width, height);
        wavePath.lineTo(0, height);
        wavePath.close();

        canvas.drawPath(wavePath, wavePaint);

        canvas.restore();

        // Draw percentage text
        String text = (int) (waveLevel * 100) + "%";
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textHeight = fm.descent - fm.ascent;
        canvas.drawText(text, centerX, centerY + textHeight / 4, textPaint);
    }
}
