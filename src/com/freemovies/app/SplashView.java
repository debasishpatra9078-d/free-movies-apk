package com.freemovies.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.CornerPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Cinematic launch intro styled to match the Free Movies frosted-glass aurora logo
 * (#0B0A24 cosmic indigo base, violet/pink/cyan drifting glow, glossy glass play emblem,
 * ice-cyan FREE eyebrow, crisp white MOVIES wordmark, and glowing aurora underline sweep).
 */
public class SplashView extends View {

    private final Paint violetGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cyanGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinkGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeGlossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint eyebrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path playPath = new Path();
    private final Path badgeClipPath = new Path();
    private final RectF glossRect = new RectF();

    private ValueAnimator animator;
    private float progress = 0f;
    private float w, h;

    public SplashView(Context context) {
        super(context);
        init();
    }

    public SplashView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SplashView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setColor(0xFFA5F3FC);
        ringPaint.setStrokeWidth(3f);

        badgeStrokePaint.setStyle(Paint.Style.STROKE);
        badgeStrokePaint.setStrokeWidth(3.5f);

        playPaint.setColor(0xFFFFFFFF);
        playPaint.setStyle(Paint.Style.FILL);
        playPaint.setPathEffect(new CornerPathEffect(6f));

        Typeface bold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);

        eyebrowPaint.setColor(0xFFB6F6FF);
        eyebrowPaint.setTypeface(bold);
        eyebrowPaint.setTextAlign(Paint.Align.CENTER);
        eyebrowPaint.setLetterSpacing(0.32f);
        eyebrowPaint.setShadowLayer(6f, 0f, 2f, 0xB307061A);

        titlePaint.setColor(0xFFFFFFFF);
        titlePaint.setTypeface(bold);
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setLetterSpacing(0.08f);
        titlePaint.setShadowLayer(12f, 0f, 3f, 0x997C3AED);

        linePaint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldw, int oldh) {
        super.onSizeChanged(width, height, oldw, oldh);
        w = width;
        h = height;
        float minDim = Math.max(1f, Math.min(w, h));

        violetGlowPaint.setShader(new RadialGradient(
                0f, 0f, minDim * 0.56f,
                new int[]{0x757C3AED, 0x2B7C3AED, 0x007C3AED},
                new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP
        ));
        cyanGlowPaint.setShader(new RadialGradient(
                0f, 0f, minDim * 0.58f,
                new int[]{0x6B06B6D4, 0x2606B6D4, 0x0006B6D4},
                new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP
        ));
        pinkGlowPaint.setShader(new RadialGradient(
                0f, 0f, minDim * 0.42f,
                new int[]{0x5CEC4899, 0x1CEC4899, 0x00EC4899},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(0xFF0B0A24);
        if (w <= 0f || h <= 0f) {
            return;
        }
        float cx = w * 0.5f;
        float cy = h * 0.48f;
        float minDim = Math.min(w, h);

        float glowAlpha = Math.min(1f, progress * 1.5f);
        int gA = (int) (255 * glowAlpha);

        canvas.save();
        canvas.translate(cx - minDim * 0.24f + minDim * 0.08f * progress, cy - minDim * 0.16f + minDim * 0.04f * progress);
        violetGlowPaint.setAlpha(gA);
        canvas.drawCircle(0f, 0f, minDim * 0.56f, violetGlowPaint);
        canvas.restore();

        canvas.save();
        canvas.translate(cx + minDim * 0.26f - minDim * 0.08f * progress, cy + minDim * 0.16f - minDim * 0.04f * progress);
        cyanGlowPaint.setAlpha(gA);
        canvas.drawCircle(0f, 0f, minDim * 0.58f, cyanGlowPaint);
        canvas.restore();

        canvas.save();
        canvas.translate(cx + minDim * 0.16f - minDim * 0.05f * progress, cy - minDim * 0.20f + minDim * 0.05f * progress);
        pinkGlowPaint.setAlpha(gA);
        canvas.drawCircle(0f, 0f, minDim * 0.42f, pinkGlowPaint);
        canvas.restore();

        float scale = 0.88f + 0.12f * progress;
        int alpha = (int) (255 * Math.min(1f, progress * 2.1f));

        canvas.save();
        canvas.translate(cx, cy);
        canvas.scale(scale, scale);

        float badgeR = minDim * 0.092f;
        float badgeY = -minDim * 0.138f;

        float rippleR = badgeR * (1.02f + 0.46f * progress);
        ringPaint.setAlpha((int) (175 * (1f - progress * 0.82f)));
        canvas.drawCircle(0f, badgeY, rippleR, ringPaint);

        badgeShadowPaint.setShader(new RadialGradient(
                0f, badgeY + badgeR * 0.16f, badgeR * 1.25f,
                new int[]{0x80050318, 0x00050318},
                null,
                Shader.TileMode.CLAMP
        ));
        badgeShadowPaint.setAlpha(alpha);
        canvas.drawCircle(0f, badgeY + badgeR * 0.12f, badgeR * 1.15f, badgeShadowPaint);

        badgeFillPaint.setShader(new RadialGradient(
                -badgeR * 0.28f, badgeY - badgeR * 0.42f, badgeR * 1.65f,
                new int[]{0x99FFFFFF, 0x887C3AED, 0xCC17143B, 0x9906B6D4},
                new float[]{0f, 0.36f, 0.78f, 1f},
                Shader.TileMode.CLAMP
        ));
        badgeFillPaint.setAlpha(alpha);
        canvas.drawCircle(0f, badgeY, badgeR, badgeFillPaint);

        badgeClipPath.reset();
        badgeClipPath.addCircle(0f, badgeY, badgeR - 1f, Path.Direction.CW);
        glossRect.set(-badgeR * 0.84f, badgeY - badgeR * 0.92f, badgeR * 0.84f, badgeY - badgeR * 0.04f);
        badgeGlossPaint.setShader(new LinearGradient(
                0f, glossRect.top, 0f, glossRect.bottom,
                new int[]{0xBAFFFFFF, 0x26FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        ));
        badgeGlossPaint.setAlpha(alpha);
        canvas.save();
        canvas.clipPath(badgeClipPath);
        canvas.drawOval(glossRect, badgeGlossPaint);
        canvas.restore();

        badgeStrokePaint.setShader(new LinearGradient(
                -badgeR, badgeY - badgeR, badgeR, badgeY + badgeR,
                new int[]{0xF5FFFFFF, 0x40FFFFFF, 0xE67DD3FC},
                new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP
        ));
        badgeStrokePaint.setAlpha(alpha);
        canvas.drawCircle(0f, badgeY, badgeR, badgeStrokePaint);

        playPath.reset();
        float tri = badgeR * 0.44f;
        playPath.moveTo(-tri * 0.70f, badgeY - tri);
        playPath.lineTo(tri * 1.06f, badgeY);
        playPath.lineTo(-tri * 0.70f, badgeY + tri);
        playPath.close();
        playPaint.setAlpha(alpha);
        canvas.drawPath(playPath, playPaint);

        eyebrowPaint.setTextSize(minDim * 0.042f);
        eyebrowPaint.setAlpha(alpha);
        canvas.drawText("FREE", 0f, badgeY + badgeR + minDim * 0.095f, eyebrowPaint);

        float titleSize = minDim * 0.138f;
        titlePaint.setTextSize(titleSize);
        titlePaint.setAlpha(alpha);
        float titleY = badgeY + badgeR + minDim * 0.228f;
        canvas.drawText("MOVIES", 0f, titleY, titlePaint);

        float maxLineW = minDim * 0.50f;
        float curLineW = Math.max(2f, maxLineW * Math.min(1f, progress * 1.25f));
        float lineY = titleY + minDim * 0.048f;
        float lineH = Math.max(3f, minDim * 0.0085f);
        linePaint.setShader(new LinearGradient(
                -curLineW * 0.5f, lineY, curLineW * 0.5f, lineY,
                new int[]{0x007C3AED, 0xFF7C3AED, 0xFFEC4899, 0xFF06B6D4, 0xFFA5F3FC, 0x0006B6D4},
                new float[]{0f, 0.18f, 0.42f, 0.68f, 0.85f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(
                -curLineW * 0.5f, lineY, curLineW * 0.5f, lineY + lineH,
                lineH, lineH, linePaint
        );

        canvas.restore();
    }

    private void startAnim() {
        if (animator != null || getVisibility() != VISIBLE || !isAttachedToWindow()) {
            return;
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1100L);
        animator.setInterpolator(new DecelerateInterpolator(2.0f));
        animator.addUpdateListener(anim -> {
            progress = (float) anim.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    private void stopAnim() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startAnim();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnim();
        super.onDetachedFromWindow();
    }
}
