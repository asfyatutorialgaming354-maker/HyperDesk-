package com.aazid.hyperdesk.ai;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.aazid.hyperdesk.R;

/**
 * Lightweight animated AI Orb view with IDLE, THINKING, LISTENING, and SPEAKING modes.
 * Automatically pauses frame scheduling when hidden, detached, IDLE, or when animations are reduced.
 */
public class AiOrbView extends View {

    public enum State {
        IDLE,
        THINKING,
        LISTENING,
        SPEAKING
    }

    private State state = State.IDLE;
    private boolean reduceAnimations = false;
    private float voiceLevel = 0f; // 0..1
    private float phase = 0f;
    private long lastTickMs = 0L;
    private boolean animating = false;

    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int coreColor;
    private int glowColor;
    private int accentLight;

    private final Runnable frameTask = new Runnable() {
        @Override
        public void run() {
            if (!animating) return;
            long now = SystemClock.uptimeMillis();
            float dt = (lastTickMs == 0L) ? 0.032f : Math.min(0.08f, (now - lastTickMs) / 1000f);
            lastTickMs = now;
            float speed = (state == State.THINKING) ? 3.8f
                    : (state == State.LISTENING) ? 4.4f
                    : (state == State.SPEAKING) ? 3.2f : 0.8f;
            phase = (phase + dt * speed) % (float) (Math.PI * 2.0);
            invalidate();
            if (animating && isAttachedToView() && getVisibility() == VISIBLE) {
                postDelayed(this, 32L); // ~30fps cap for 2-3GB RAM battery friendliness
            } else {
                animating = false;
            }
        }
    };

    public AiOrbView(Context context) {
        super(context);
        init(context);
    }

    public AiOrbView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public AiOrbView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        coreColor = ContextCompat.getColor(context, R.color.art_ai_orb_core);
        glowColor = ContextCompat.getColor(context, R.color.art_ai_orb_glow);
        accentLight = ContextCompat.getColor(context, R.color.art_accent_light);
        ringPaint.setStyle(Paint.Style.STROKE);
        highlightPaint.setStyle(Paint.Style.FILL);
        highlightPaint.setColor(Color.argb(115, 255, 255, 255));
    }

    public void setReduceAnimations(boolean reduce) {
        this.reduceAnimations = reduce;
        updateAnimationLoop();
        invalidate();
    }

    public void setState(State nextState) {
        if (nextState == null) nextState = State.IDLE;
        if (this.state == nextState) return;
        this.state = nextState;
        if (nextState != State.LISTENING) {
            this.voiceLevel = 0f;
        }
        updateAnimationLoop();
        invalidate();
    }

    public State getState() {
        return state;
    }

    public void setVoiceLevel(float rmsDb) {
        // Normalize Android SpeechRecognizer RMS (-2..10 typical) into 0..1
        float norm = Math.max(0f, Math.min(1f, (rmsDb + 2f) / 12f));
        this.voiceLevel = this.voiceLevel * 0.45f + norm * 0.55f;
        if (state == State.LISTENING && !animating) {
            invalidate();
        }
    }

    private boolean isAttachedToView() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            return isAttachedToWindow();
        }
        return getWindowToken() != null;
    }

    private void updateAnimationLoop() {
        boolean shouldAnimate = !reduceAnimations
                && state != State.IDLE
                && getVisibility() == VISIBLE
                && isAttachedToView();
        if (shouldAnimate && !animating) {
            animating = true;
            lastTickMs = SystemClock.uptimeMillis();
            removeCallbacks(frameTask);
            post(frameTask);
        } else if (!shouldAnimate && animating) {
            animating = false;
            removeCallbacks(frameTask);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateAnimationLoop();
    }

    @Override
    protected void onDetachedFromWindow() {
        animating = false;
        removeCallbacks(frameTask);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        updateAnimationLoop();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateShaders(w, h);
    }

    private void updateShaders(int w, int h) {
        if (w <= 0 || h <= 0) return;
        float cx = w / 2f;
        float cy = h / 2f;
        float r = Math.min(w, h) * 0.48f;
        glowPaint.setShader(new RadialGradient(
                cx, cy, Math.max(2f, r),
                new int[]{withAlpha(glowColor, 150), withAlpha(coreColor, 55), Color.TRANSPARENT},
                new float[]{0.2f, 0.68f, 1f},
                Shader.TileMode.CLAMP));

        corePaint.setShader(new RadialGradient(
                cx - r * 0.14f, cy - r * 0.16f, Math.max(2f, r * 0.72f),
                new int[]{Color.WHITE, glowColor, coreColor},
                new float[]{0f, 0.45f, 1f},
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cx = w / 2f;
        float cy = h / 2f;
        float baseR = Math.min(w, h) * 0.30f;

        float pulse = 0f;
        if (!reduceAnimations && state != State.IDLE) {
            pulse = (float) Math.sin(phase) * 0.09f;
            if (state == State.LISTENING) {
                pulse += voiceLevel * 0.16f;
            } else if (state == State.SPEAKING) {
                pulse += Math.abs((float) Math.sin(phase * 1.7f)) * 0.08f;
            }
        }

        // Outer ambient halo
        canvas.drawCircle(cx, cy, baseR * (1.42f + pulse), glowPaint);

        // State wave rings
        if (state == State.LISTENING || state == State.SPEAKING) {
            float waveSpread = (state == State.LISTENING) ? (0.35f + voiceLevel * 0.35f) : 0.30f;
            float ring1 = baseR * (1.08f + ((phase / (float) (Math.PI * 2.0)) % 1f) * waveSpread);
            ringPaint.setColor(withAlpha(glowColor, 145));
            ringPaint.setStrokeWidth(Math.max(1.5f, baseR * 0.10f));
            canvas.drawCircle(cx, cy, ring1, ringPaint);
        } else if (state == State.THINKING) {
            ringPaint.setColor(withAlpha(accentLight, 210));
            ringPaint.setStrokeWidth(Math.max(2f, baseR * 0.13f));
            float arcR = baseR * 1.18f;
            float startDeg = (float) Math.toDegrees(phase * 2.0);
            canvas.drawArc(cx - arcR, cy - arcR, cx + arcR, cy + arcR, startDeg, 120f, false, ringPaint);
            canvas.drawArc(cx - arcR, cy - arcR, cx + arcR, cy + arcR, startDeg + 180f, 90f, false, ringPaint);
        }

        // Inner orb sphere
        float orbR = baseR * (0.94f + pulse * 0.5f);
        canvas.drawCircle(cx, cy, orbR, corePaint);

        // Subtle top-left specular gleam
        canvas.drawCircle(cx - orbR * 0.28f, cy - orbR * 0.28f, orbR * 0.24f, highlightPaint);
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(color), Color.green(color), Color.blue(color));
    }
}
