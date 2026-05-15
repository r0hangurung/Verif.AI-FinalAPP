package com.example.myapplication;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import androidx.core.content.ContextCompat;

public class SemiCircleGaugeView extends View {
    private static final int DEFAULT_MAX = 100;
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();
    private int progress = 0;
    private int max = DEFAULT_MAX;
    private float strokeWidth;

    public SemiCircleGaugeView(Context context) {
        super(context);
        init(context);
    }

    public SemiCircleGaugeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public SemiCircleGaugeView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        strokeWidth = getResources().getDisplayMetrics().density * 8f;

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokeWidth);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(0xFF222222);

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokeWidth);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(ContextCompat.getColor(context, R.color.accent_purple_main));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int width = widthSize;
        if (width <= 0) width = 200;

        // Height is half width plus padding for stroke thickness
        int height = width / 2 + (int) (strokeWidth / 2f) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        float halfStroke = strokeWidth / 2f;
        // The arc is in the top half of a square of (width - strokeWidth)
        arcBounds.set(
                halfStroke + getPaddingLeft(),
                halfStroke + getPaddingTop(),
                width - halfStroke - getPaddingRight(),
                width - halfStroke - getPaddingTop()
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawArc(arcBounds, 180f, 180f, false, trackPaint);
        float sweep = (progress / (float) max) * 180f;
        if (sweep > 0f) {
            canvas.drawArc(arcBounds, 180f, sweep, false, progressPaint);
        }
    }

    public void setProgress(int progress) {
        this.progress = Math.max(0, Math.min(progress, max));
        updateColor();
        invalidate();
    }

    private void updateColor() {
        int colorRes;
        if (progress <= 30) {
            colorRes = R.color.gauge_green;
        } else if (progress <= 70) {
            colorRes = R.color.gauge_yellow;
        } else {
            colorRes = R.color.gauge_red;
        }
        progressPaint.setColor(ContextCompat.getColor(getContext(), colorRes));
    }

    public int getProgress() {
        return progress;
    }
}
