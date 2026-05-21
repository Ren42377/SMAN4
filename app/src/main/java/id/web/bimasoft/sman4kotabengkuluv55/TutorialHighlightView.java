package id.web.bimasoft.sman4kotabengkuluv55;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

final class TutorialHighlightView extends View {
    interface StepListener {
        void onFinished();
    }

    private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path dimPath = new Path();
    private final RectF cardRect = new RectF();
    private final RectF highlightRect = new RectF();

    private final StepListener listener;
    private final Step[] steps;
    private Step currentStep;
    private int stepIndex = 0;
    private float pulse;
    private float transition = 1f;
    private ValueAnimator pulseAnimator;
    private ValueAnimator transitionAnimator;

    TutorialHighlightView(Context context, StepListener listener, Step... steps) {
        this(context, listener, false, steps);
    }

    TutorialHighlightView(Context context, StepListener listener, boolean forceWhitePopup, Step... steps) {
        super(context);
        this.steps = steps;
        this.currentStep = steps[0];
        this.listener = listener;

        setClickable(true);
        setAlpha(0f);
        setScaleX(1.03f);
        setScaleY(1.03f);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            setElevation(dp(20));
        }
        animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(260)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        applyPopupColors(context, forceWhitePopup);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(dp(3));
        titlePaint.setTextSize(dp(18));
        titlePaint.setFakeBoldText(true);
        bodyPaint.setTextSize(dp(14));
        hintPaint.setTextSize(dp(12));
    }

    private void applyPopupColors(Context context, boolean forceWhitePopup) {
        boolean night = (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        boolean lightPopup = forceWhitePopup || !night;

        dimPaint.setColor(lightPopup ? Color.parseColor("#99000000") : Color.parseColor("#B8131313"));
        ringPaint.setColor(lightPopup ? Color.parseColor("#FF6200EE") : Color.parseColor("#C9BFFF"));
        cardPaint.setColor(lightPopup ? Color.WHITE : Color.parseColor("#1C1B1B"));
        titlePaint.setColor(lightPopup ? Color.parseColor("#DD000000") : Color.parseColor("#E5E2E1"));
        bodyPaint.setColor(lightPopup ? Color.parseColor("#99000000") : Color.parseColor("#DAD6E2"));
        hintPaint.setColor(lightPopup ? Color.parseColor("#7A000000") : Color.parseColor("#99C9C4D3"));
    }

    void start() {
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f);
        pulseAnimator.setDuration(1050);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseAnimator.addUpdateListener(animation -> {
            pulse = (float) animation.getAnimatedValue();
            invalidate();
        });
        pulseAnimator.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP) {
            float x = event.getX();
            float y = event.getY();
            if (cardRect.contains(x, y)) {
                advance();
            }
            return true;
        }
        return true;
    }

    private void advance() {
        if (stepIndex + 1 < steps.length) {
            stepIndex++;
            animateTo(steps[stepIndex]);
            return;
        }

        animate()
                .alpha(0f)
                .scaleX(0.985f)
                .scaleY(0.985f)
                .setDuration(220)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> {
            stopAnimators();
            if (listener != null) {
                listener.onFinished();
            }
        }).start();
    }

    private void animateTo(Step target) {
        Step start = currentStep;
        Step end = target;
        if (transitionAnimator != null) {
            transitionAnimator.cancel();
        }
        transitionAnimator = ValueAnimator.ofFloat(0f, 1f);
        transitionAnimator.setDuration(420);
        transitionAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        transitionAnimator.addUpdateListener(animation -> {
            transition = (float) animation.getAnimatedValue();
            currentStep = Step.lerp(start, end, transition);
            if (transition > 0.45f) {
                currentStep.title = end.title;
                currentStep.body = end.body;
                currentStep.hint = end.hint;
            }
            invalidate();
        });
        transitionAnimator.start();
    }

    private void stopAnimators() {
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
        if (transitionAnimator != null) {
            transitionAnimator.cancel();
            transitionAnimator = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnimators();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (currentStep == null) return;

        float r = currentStep.radius + dp(10);
        dimPath.reset();
        dimPath.setFillType(Path.FillType.EVEN_ODD);
        dimPath.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
        if (currentStep.isBar) {
            highlightRect.set(
                    currentStep.centerX - (currentStep.width / 2f),
                    currentStep.centerY - (currentStep.height / 2f),
                    currentStep.centerX + (currentStep.width / 2f),
                    currentStep.centerY + (currentStep.height / 2f)
            );
            dimPath.addRoundRect(highlightRect, dp(14), dp(14), Path.Direction.CW);
        } else {
            dimPath.addCircle(currentStep.centerX, currentStep.centerY, r, Path.Direction.CW);
        }
        canvas.drawPath(dimPath, dimPaint);

        ringPaint.setAlpha((int) (255 * (1f - (pulse * 0.55f))));
        if (currentStep.isBar) {
            float grow = dp(5) + (pulse * dp(8));
            RectF ringRect = new RectF(highlightRect);
            ringRect.inset(-grow, -grow);
            canvas.drawRoundRect(ringRect, dp(18), dp(18), ringPaint);
        } else {
            float ringRadius = currentStep.radius + dp(13) + (pulse * dp(12));
            canvas.drawCircle(currentStep.centerX, currentStep.centerY, ringRadius, ringPaint);
            highlightRect.set(
                    currentStep.centerX - currentStep.radius - dp(8),
                    currentStep.centerY - currentStep.radius - dp(8),
                    currentStep.centerX + currentStep.radius + dp(8),
                    currentStep.centerY + currentStep.radius + dp(8)
            );
        }

        drawCard(canvas);
    }

    private void drawCard(Canvas canvas) {
        float cardWidth = Math.min(getWidth() - dp(36), dp(330));

        // Calculate dynamic card height based on body text
        float bodyMaxWidth = cardWidth - dp(36);
        int bodyLines = measureWrappedLines(currentStep.body, bodyMaxWidth, bodyPaint);
        float dynamicHeight = dp(34) + dp(30) + (bodyLines * dp(21)) + dp(24) + dp(18);
        dynamicHeight = Math.max(dp(120), dynamicHeight);

        float preferredLeft = currentStep.centerX - (cardWidth * 0.82f);
        float cardLeft = Math.max(dp(18), Math.min(getWidth() - cardWidth - dp(18), preferredLeft));
        float cardTop = currentStep.centerY + currentStep.radius + dp(42);
        if (cardTop + dynamicHeight > getHeight() - dp(20)) {
            cardTop = Math.max(dp(24), currentStep.centerY - currentStep.radius - dynamicHeight - dp(22));
        }

        cardRect.set(cardLeft, cardTop, cardLeft + cardWidth, cardTop + dynamicHeight);
        canvas.drawRoundRect(cardRect, dp(18), dp(18), cardPaint);
        ringPaint.setAlpha(130);
        canvas.drawRoundRect(cardRect, dp(18), dp(18), ringPaint);

        float x = cardRect.left + dp(18);
        float y = cardRect.top + dp(34);
        canvas.drawText(currentStep.title, x, y, titlePaint);
        float bodyEndY = drawWrappedText(canvas, currentStep.body, x, y + dp(30), cardWidth - dp(36), bodyPaint, dp(21));
        canvas.drawText(currentStep.hint, x, Math.min(cardRect.bottom - dp(18), bodyEndY + dp(24)), hintPaint);
    }

    private int measureWrappedLines(String text, float maxWidth, Paint paint) {
        if (text == null || text.isEmpty()) return 1;
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int lines = 1;
        for (String word : words) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (paint.measureText(candidate) > maxWidth && line.length() > 0) {
                line.setLength(0);
                line.append(word);
                lines++;
            } else {
                line.setLength(0);
                line.append(candidate);
            }
        }
        return lines;
    }

    private float drawWrappedText(Canvas canvas, String text, float x, float y, float maxWidth, Paint paint, int lineHeight) {
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        float lineY = y;
        for (String word : words) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (paint.measureText(candidate) > maxWidth && line.length() > 0) {
                canvas.drawText(line.toString(), x, lineY, paint);
                line.setLength(0);
                line.append(word);
                lineY += lineHeight;
            } else {
                line.setLength(0);
                line.append(candidate);
            }
        }
        if (line.length() > 0) {
            canvas.drawText(line.toString(), x, lineY, paint);
        }
        return lineY;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    static final class Step {
        float centerX;
        float centerY;
        float radius;
        float width;
        float height;
        boolean isBar;
        String title;
        String body;
        String hint;

        Step(float centerX, float centerY, float radius, String title, String body, String hint) {
            this.centerX = centerX;
            this.centerY = centerY;
            this.radius = radius;
            this.width = radius * 2f;
            this.height = radius * 2f;
            this.title = title;
            this.body = body;
            this.hint = hint;
        }

        Step(float centerX, float centerY, float width, float height, String title, String body, String hint) {
            this.centerX = centerX;
            this.centerY = centerY;
            this.radius = Math.max(width, height) / 2f;
            this.width = width;
            this.height = height;
            this.isBar = true;
            this.title = title;
            this.body = body;
            this.hint = hint;
        }

        static Step lerp(Step start, Step end, float t) {
            Step step = new Step(
                    start.centerX + ((end.centerX - start.centerX) * t),
                    start.centerY + ((end.centerY - start.centerY) * t),
                    start.radius + ((end.radius - start.radius) * t),
                    start.title,
                    start.body,
                    start.hint
            );
            step.width = start.width + ((end.width - start.width) * t);
            step.height = start.height + ((end.height - start.height) * t);
            step.isBar = (t >= 1f) ? end.isBar : (start.isBar || end.isBar);
            return step;
        }
    }
}
