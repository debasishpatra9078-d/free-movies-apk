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
import android.view.animation.LinearInterpolator;

/**
 * Animated frosted-glass "Free Movies" emblem designed to match the 3-lines menu button
 * (.menu-btn & bg_icon_btn.xml) seamlessly:
 *  - Exact 12dp corner radius, 1.5dp white -> violet -> sky-cyan gradient border
 *  - Exact cosmic-indigo glass fill (#17143B -> #0F0E28) with subtle interior aurora shimmer
 *  - Luminous white -> ice-cyan -> soft-violet play emblem and FREE / MOVIES wordmark
 */
public class FreeMoviesLogoView extends View {

    private final RectF outerRect = new RectF();
    private final RectF innerRect = new RectF();
    private final RectF glossDomeRect = new RectF();
    private final Path innerClipPath = new Path();
    private final Path shimmerPath = new Path();
    private final Path playPath = new Path();

    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint violetOrbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cyanOrbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint topSheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint playCircleFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playCircleGlossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playCircleRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playTriPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint freeTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint moviesTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);

    private ValueAnimator animator;
    private float elapsedSec = 0f;
    private float lastW = 0f;
    private float lastH = 0f;
    private float strokePx = 0f;
    private float outerRadiusPx = 0f;
    private float innerRadiusPx = 0f;
    private float playCx = 0f;
    private float playCy = 0f;
    private float playR = 0f;
    private float textX = 0f;
    private float freeBaseline = 0f;
    private float moviesBaseline = 0f;

    public FreeMoviesLogoView(Context context) {
        super(context);
        init();
    }

    public FreeMoviesLogoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public FreeMoviesLogoView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        Typeface sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);

        borderPaint.setStyle(Paint.Style.STROKE);
        fillPaint.setStyle(Paint.Style.FILL);
        topSheenPaint.setStyle(Paint.Style.STROKE);
        playCircleFillPaint.setStyle(Paint.Style.FILL);
        playCircleGlossPaint.setStyle(Paint.Style.FILL);
        playCircleRimPaint.setStyle(Paint.Style.STROKE);
        playTriPaint.setStyle(Paint.Style.FILL);
        playTriPaint.setPathEffect(new CornerPathEffect(3f));

        freeTextPaint.setTypeface(sansBold);
        freeTextPaint.setLetterSpacing(0.16f);
        freeTextPaint.setColor(0xFFB6F6FF);
        freeTextPaint.setHinting(Paint.HINTING_ON);

        moviesTextPaint.setTypeface(sansBold);
        moviesTextPaint.setLetterSpacing(0.04f);
        moviesTextPaint.setColor(0xFFFFFFFF);
        moviesTextPaint.setHinting(Paint.HINTING_ON);
    }

    private void ensureGeometry(float vw, float vh) {
        if (vw == lastW && vh == lastH) {
            return;
        }
        lastW = vw;
        lastH = vh;

        float density = getResources().getDisplayMetrics().density;
        // Exact match to bg_icon_btn.xml and .menu-btn (1.5dp border, 12dp corner radius on 44dp height)
        strokePx = 1.5f * density;
        float half = strokePx * 0.5f;
        outerRadiusPx = Math.min(vh * 0.42f, 12f * density);
        innerRadiusPx = Math.max(2f, outerRadiusPx - strokePx);

        outerRect.set(half, half, vw - half, vh - half);
        innerRect.set(strokePx, strokePx, vw - strokePx, vh - strokePx);

        innerClipPath.reset();
        innerClipPath.addRoundRect(innerRect, innerRadiusPx, innerRadiusPx, Path.Direction.CW);

        borderPaint.setStrokeWidth(strokePx);
        borderPaint.setShader(new LinearGradient(
                0f, 0f, vw, vh,
                new int[]{0xEBFFFFFF, 0xB87C3AED, 0xE67DD3FC},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));

        fillPaint.setShader(new LinearGradient(
                0f, 0f, vw, vh,
                new int[]{0xFF17143B, 0xFF0F0E28},
                null,
                Shader.TileMode.CLAMP
        ));

        violetOrbPaint.setShader(new RadialGradient(
                0f, 0f, vh * 1.15f,
                new int[]{0x667C3AED, 0x1F7C3AED, 0x007C3AED},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
        ));
        cyanOrbPaint.setShader(new RadialGradient(
                0f, 0f, vh * 1.15f,
                new int[]{0x5C06B6D4, 0x1A06B6D4, 0x0006B6D4},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
        ));

        topSheenPaint.setStrokeWidth(1.0f * density);
        topSheenPaint.setShader(new LinearGradient(
                outerRadiusPx, 0f, vw - outerRadiusPx, 0f,
                new int[]{0x00FFFFFF, 0x52FFFFFF, 0x3D9EF2FF, 0x00FFFFFF},
                new float[]{0f, 0.28f, 0.72f, 1f},
                Shader.TileMode.CLAMP
        ));

        float band = vh * 0.65f;
        shimmerPath.reset();
        shimmerPath.moveTo(-band, 0f);
        shimmerPath.lineTo(-band * 0.3f, 0f);
        shimmerPath.lineTo(-band * 0.9f, vh);
        shimmerPath.lineTo(-band * 1.6f, vh);
        shimmerPath.close();
        shimmerPaint.setShader(new LinearGradient(
                -band * 1.6f, 0f, -band * 0.3f, 0f,
                new int[]{0x00FFFFFF, 0x33FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));

        // Play emblem inside the card, matching the 3-lines luminous gradient palette
        playR = vh * 0.285f;
        playCx = strokePx + 9f * density + playR;
        playCy = vh * 0.5f;

        playCircleFillPaint.setShader(new RadialGradient(
                playCx - playR * 0.3f, playCy - playR * 0.4f, playR * 1.6f,
                new int[]{0x66FFFFFF, 0x557C3AED, 0xB817143B, 0x6606B6D4},
                new float[]{0f, 0.38f, 0.78f, 1f},
                Shader.TileMode.CLAMP
        ));

        glossDomeRect.set(playCx - playR * 0.8f, playCy - playR * 0.88f, playCx + playR * 0.8f, playCy - playR * 0.06f);
        playCircleGlossPaint.setShader(new LinearGradient(
                playCx, glossDomeRect.top, playCx, glossDomeRect.bottom,
                new int[]{0x9EFFFFFF, 0x1EFFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        ));

        playCircleRimPaint.setStrokeWidth(1.25f * density);
        playCircleRimPaint.setShader(new LinearGradient(
                playCx - playR, playCy - playR, playCx + playR, playCy + playR,
                new int[]{0xEEFFFFFF, 0x36FFFFFF, 0xE67DD3FC},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));

        float tri = playR * 0.44f;
        playPath.reset();
        playPath.moveTo(playCx - tri * 0.62f, playCy - tri);
        playPath.lineTo(playCx + tri * 1.08f, playCy);
        playPath.lineTo(playCx - tri * 0.62f, playCy + tri);
        playPath.close();

        // Gradient matching .menu-btn span (#FFFFFF -> #B6F6FF -> #C4B5FD)
        playTriPaint.setShader(new LinearGradient(
                playCx - tri, playCy - tri, playCx + tri, playCy + tri,
                new int[]{0xFFFFFFFF, 0xFFB6F6FF, 0xFFC4B5FD},
                new float[]{0f, 0.58f, 1f},
                Shader.TileMode.CLAMP
        ));

        textX = playCx + playR + 9f * density;
        freeTextPaint.setTextSize(vh * 0.21f);
        freeTextPaint.setShadowLayer(2f * density, 0f, 0.8f * density, 0x8007061A);
        freeBaseline = vh * 0.39f;

        moviesTextPaint.setTextSize(vh * 0.39f);
        moviesTextPaint.setShadowLayer(2.5f * density, 0f, 1f * density, 0x9907061A);
        moviesTextPaint.setShader(new LinearGradient(
                textX, vh * 0.45f, vw - 10f * density, vh * 0.82f,
                new int[]{0xFFFFFFFF, 0xFFB6F6FF, 0xFFC4B5FD},
                new float[]{0f, 0.62f, 1f},
                Shader.TileMode.CLAMP
        ));
        moviesBaseline = vh * 0.77f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float vw = getWidth();
        float vh = getHeight();
        if (vw <= 0f || vh <= 0f) {
            return;
        }
        ensureGeometry(vw, vh);

        float driftA = (float) Math.sin(elapsedSec * 0.7f);
        float driftB = (float) Math.cos(elapsedSec * 0.52f);

        // Cosmic-indigo glass interior clipped cleanly inside the 1.5dp border (no outer bleed)
        canvas.save();
        canvas.clipPath(innerClipPath);
        canvas.drawRect(innerRect, fillPaint);

        canvas.save();
        canvas.translate(vw * 0.22f + driftA * vw * 0.14f, vh * 0.28f + driftB * vh * 0.18f);
        canvas.drawCircle(0f, 0f, vh * 1.15f, violetOrbPaint);
        canvas.restore();

        canvas.save();
        canvas.translate(vw * 0.82f - driftB * vw * 0.16f, vh * 0.82f - driftA * vh * 0.16f);
        canvas.drawCircle(0f, 0f, vh * 1.15f, cyanOrbPaint);
        canvas.restore();

        canvas.drawLine(outerRadiusPx, strokePx + 0.5f, vw - outerRadiusPx, strokePx + 0.5f, topSheenPaint);

        // Subtle diagonal glass shimmer every 4.5s
        float sT = (elapsedSec % 4.5f) / 4.5f;
        if (sT > 0.36f) {
            float prog = (sT - 0.36f) / 0.64f;
            canvas.save();
            canvas.translate(prog * (vw + vh * 2.2f), 0f);
            canvas.drawPath(shimmerPath, shimmerPaint);
            canvas.restore();
        }
        canvas.restore();

        // Exact matching white -> violet -> sky-cyan gradient border (same as 3-lines menu button)
        canvas.drawRoundRect(outerRect, outerRadiusPx, outerRadiusPx, borderPaint);

        // Play button emblem
        canvas.drawCircle(playCx, playCy, playR, playCircleFillPaint);
        canvas.drawOval(glossDomeRect, playCircleGlossPaint);
        canvas.drawCircle(playCx, playCy, playR, playCircleRimPaint);
        canvas.drawPath(playPath, playTriPaint);

        // Crisp FREE / MOVIES typography
        canvas.drawText("FREE", textX, freeBaseline, freeTextPaint);
        canvas.drawText("MOVIES", textX - 1f, moviesBaseline, moviesTextPaint);
    }

    private void startAnim() {
        if (animator != null || getVisibility() != VISIBLE || !isAttachedToWindow()) {
            return;
        }
        animator = ValueAnimator.ofFloat(0f, 3600f);
        animator.setDuration(3600000L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(anim -> {
            elapsedSec = (float) anim.getAnimatedValue();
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

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE) {
            startAnim();
        } else {
            stopAnim();
        }
    }
}
