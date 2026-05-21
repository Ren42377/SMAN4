package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

public final class VerticalScaleSlider extends View {
    private static final int MAX_PROGRESS = 75;

    public interface OnScaleChangeListener {
        void onScaleChanged(int progress);
    }

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int progress = 0;
    private OnScaleChangeListener listener;

    public VerticalScaleSlider(Context context) {
        super(context);
        init();
    }

    public VerticalScaleSlider(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public VerticalScaleSlider(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        trackPaint.setColor(Color.parseColor("#E7EAF2"));
        fillPaint.setColor(Color.parseColor("#5B7CFA"));
        thumbPaint.setColor(Color.WHITE);
        thumbStrokePaint.setColor(Color.parseColor("#5B7CFA"));
        thumbStrokePaint.setStyle(Paint.Style.STROKE);
        thumbStrokePaint.setStrokeWidth(dp(2));
    }

    public void setOnScaleChangeListener(OnScaleChangeListener listener) {
        this.listener = listener;
    }

    public void setProgress(int value) {
        progress = Math.max(0, Math.min(MAX_PROGRESS, value));
        invalidate();
        if (listener != null) {
            listener.onScaleChanged(progress);
        }
    }

    public int getProgress() {
        return progress;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float top = dp(14);
        float bottom = getHeight() - dp(14);
        float radius = dp(5);
        float thumbRadius = dp(12);
        float thumbY = bottom - ((bottom - top) * progress / (float) MAX_PROGRESS);

        canvas.drawRoundRect(cx - dp(4), top, cx + dp(4), bottom, radius, radius, trackPaint);
        canvas.drawRoundRect(cx - dp(4), thumbY, cx + dp(4), bottom, radius, radius, fillPaint);
        canvas.drawCircle(cx, thumbY, thumbRadius, thumbPaint);
        canvas.drawCircle(cx, thumbY, thumbRadius, thumbStrokePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
            case MotionEvent.ACTION_UP:
                updateFromTouch(event.getY());
                return true;
            default:
                return true;
        }
    }

    private void updateFromTouch(float y) {
        float top = dp(14);
        float bottom = getHeight() - dp(14);
        float clamped = Math.max(top, Math.min(bottom, y));
        int next = Math.round(((bottom - clamped) / (bottom - top)) * MAX_PROGRESS);
        setProgress(next);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
