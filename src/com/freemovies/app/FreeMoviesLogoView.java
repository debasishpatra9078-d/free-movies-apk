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
 * Animated frosted-glass "Free Movies" header emblem:
 *  - Soft drifting violet, cyan, and pink color light (ambient behind the card and inside it)
 *  - Frosted-glass card with diagonal shimmer sweep and specular white-to-cyan border
 *  - Glossy circular play button with pulsing ripple, curved dome reflection, and rounded triangle
 *  - Crisp high-contrast FREE / MOVIES typography with subtle depth shadow
 */
public class FreeMoviesLogoView extends View {

    private static final float CARD_W = 680f;
    private static final float CARD_H = 220f;
    private static final float CARD_RX = 44f;

    private static final float PLAY_CX = 136f;
    private static final float PLAY_CY = 110f;
    private static final float PLAY_R = 62f;

    private final RectF cardRect = new RectF(0f, 0f, CARD_W, CARD_H);
    private final RectF glossDomeRect = new RectF(PLAY_CX - 54f, PLAY_CY - 58f, PLAY_CX + 54f, PLAY_CY - 2f);
    private final RectF bounceGlowRect = new RectF(PLAY_CX - 34f, PLAY_CY + 24f, PLAY_CX + 46f, PLAY_CY + 60f);

    private final Path cardClipPath = new Path();
    private final Path playClipPath = new Path();
    private final Path shimmerPath = new Path();
    private final Path playPath = new Path();

    private final Paint ambientVioletPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ambientCyanPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ambientPinkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint cardFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glassOverlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint topSheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint violetOrbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cyanOrbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinkOrbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playBodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playGlossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playBouncePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playTriShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playTriPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint freeTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint moviesTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);

    private ValueAnimator animator;
    private float elapsedSec = 0f;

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
        cardClipPath.addRoundRect(cardRect, CARD_RX, CARD_RX, Path.Direction.CW);
        playClipPath.addCircle(PLAY_CX, PLAY_CY, PLAY_R - 1f, Path.Direction.CW);

        cardFillPaint.setColor(0xFF17143B);

        glassOverlayPaint.setShader(new LinearGradient(
                0f, 0f, CARD_W, CARD_H,
                new int[]{0x42FFFFFF, 0x14FFFFFF, 0x127DD3FC},
                new float[]{0f, 0.45f, 1f},
                Shader.TileMode.CLAMP
        ));

        topSheenPaint.setStyle(Paint.Style.STROKE);
        topSheenPaint.setStrokeWidth(2.6f);
        topSheenPaint.setShader(new LinearGradient(
                52f, 2f, CARD_W - 52f, 2f,
                new int[]{0x00FFFFFF, 0xB8FFFFFF, 0x80A5F3FC, 0x00FFFFFF},
                new float[]{0f, 0.25f, 0.72f, 1f},
                Shader.TileMode.CLAMP
        ));

        cardBorderPaint.setStyle(Paint.Style.STROKE);
        cardBorderPaint.setStrokeWidth(3.0f);
        cardBorderPaint.setShader(new LinearGradient(
                0f, 0f, CARD_W, CARD_H,
                new int[]{0xF2FFFFFF, 0x2EFFFFFF, 0x59C4B5FD, 0xE07DD3FC},
                new float[]{0f, 0.42f, 0.74f, 1f},
                Shader.TileMode.CLAMP
        ));

        shimmerPath.moveTo(-220f, 0f);
        shimmerPath.lineTo(-96f, 0f);
        shimmerPath.lineTo(-184f, CARD_H);
        shimmerPath.lineTo(-308f, CARD_H);
        shimmerPath.close();
        shimmerPaint.setShader(new LinearGradient(
                -308f, 0f, -96f, 0f,
                new int[]{0x00FFFFFF, 0x47FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));

        ambientVioletPaint.setShader(new RadialGradient(
                0f, 0f, 260f,
                new int[]{0x6B7C3AED, 0x247C3AED, 0x007C3AED},
                new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP
        ));
        ambientCyanPaint.setShader(new RadialGradient(
                0f, 0f, 260f,
                new int[]{0x6B06B6D4, 0x2406B6D4, 0x0006B6D4},
                new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP
        ));
        ambientPinkPaint.setShader(new RadialGradient(
                0f, 0f, 200f,
                new int[]{0x5CEC4899, 0x1CEC4899, 0x00EC4899},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));

        violetOrbPaint.setShader(new RadialGradient(
                0f, 0f, 250f,
                new int[]{0xD97C3AED, 0x557C3AED, 0x007C3AED},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));
        cyanOrbPaint.setShader(new RadialGradient(
                0f, 0f, 260f,
                new int[]{0xD906B6D4, 0x5506B6D4, 0x0006B6D4},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));
        pinkOrbPaint.setShader(new RadialGradient(
                0f, 0f, 190f,
                new int[]{0xC8EC4899, 0x44EC4899, 0x00EC4899},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));

        ripplePaint.setStyle(Paint.Style.STROKE);
        ripplePaint.setColor(0xFFA5F3FC);
        ripplePaint.setStrokeWidth(2.6f);

        playShadowPaint.setShader(new RadialGradient(
                PLAY_CX, PLAY_CY + 10f, PLAY_R * 1.24f,
                new int[]{0x8A050318, 0x33050318, 0x00050318},
                new float[]{0f, 0.62f, 1f},
                Shader.TileMode.CLAMP
        ));

        playBodyPaint.setShader(new RadialGradient(
                PLAY_CX - 18f, PLAY_CY - 28f, PLAY_R * 1.65f,
                new int[]{0x80FFFFFF, 0x4D7C3AED, 0xA60F1033, 0x7306B6D4},
                new float[]{0f, 0.36f, 0.78f, 1f},
                Shader.TileMode.CLAMP
        ));

        playGlossPaint.setShader(new LinearGradient(
                PLAY_CX, glossDomeRect.top, PLAY_CX, glossDomeRect.bottom,
                new int[]{0xC4FFFFFF, 0x30FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
        ));

        playBouncePaint.setShader(new RadialGradient(
                PLAY_CX + 8f, PLAY_CY + 44f, 44f,
                new int[]{0x6667E8F9, 0x0067E8F9},
                null,
                Shader.TileMode.CLAMP
        ));

        playRimPaint.setStyle(Paint.Style.STROKE);
        playRimPaint.setStrokeWidth(3.0f);
        playRimPaint.setShader(new LinearGradient(
                PLAY_CX - PLAY_R, PLAY_CY - PLAY_R, PLAY_CX + PLAY_R, PLAY_CY + PLAY_R,
                new int[]{0xFAFFFFFF, 0x38FFFFFF, 0xE667E8F9},
                new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP
        ));

        playPath.moveTo(PLAY_CX - 15f, PLAY_CY - 27f);
        playPath.lineTo(PLAY_CX + 30f, PLAY_CY);
        playPath.lineTo(PLAY_CX - 15f, PLAY_CY + 27f);
        playPath.close();

        CornerPathEffect roundTri = new CornerPathEffect(9f);
        playTriShadowPaint.setColor(0x6606041C);
        playTriShadowPaint.setStyle(Paint.Style.FILL);
        playTriShadowPaint.setPathEffect(roundTri);

        playTriPaint.setShader(new LinearGradient(
                PLAY_CX, PLAY_CY - 28f, PLAY_CX, PLAY_CY + 28f,
                0xFFFFFFFF, 0xFFE0F2FE,
                Shader.TileMode.CLAMP
        ));
        playTriPaint.setStyle(Paint.Style.FILL);
        playTriPaint.setPathEffect(roundTri);

        Typeface sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);

        freeTextPaint.setColor(0xFFB6F6FF);
        freeTextPaint.setTypeface(sansBold);
        freeTextPaint.setTextSize(37f);
        freeTextPaint.setLetterSpacing(0.18f);
        freeTextPaint.setHinting(Paint.HINTING_ON);
        freeTextPaint.setShadowLayer(4f, 0f, 2f, 0xB307061A);

        moviesTextPaint.setColor(0xFFFFFFFF);
        moviesTextPaint.setTypeface(sansBold);
        moviesTextPaint.setTextSize(80f);
        moviesTextPaint.setLetterSpacing(0.03f);
        moviesTextPaint.setHinting(Paint.HINTING_ON);
        moviesTextPaint.setShadowLayer(5f, 0f, 2.5f, 0xB807061A);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float vw = getWidth();
        float vh = getHeight();
        if (vw <= 0f || vh <= 0f) {
            return;
        }

        float scale = Math.min((vw * 0.98f) / CARD_W, (vh * 0.84f) / CARD_H);
        float tx = 0f;
        float ty = (vh - CARD_H * scale) * 0.5f;

        float driftA = (float) Math.sin(elapsedSec * 0.68f);
        float driftB = (float) Math.cos(elapsedSec * 0.52f);
        float driftC = (float) Math.sin(elapsedSec * 0.58f + 1.4f);

        canvas.save();
        canvas.translate(tx, ty);
        canvas.scale(scale, scale);

        canvas.save();
        canvas.translate(115f + driftA * 68f, 55f + driftB * 30f);
        canvas.drawCircle(0f, 0f, 260f, ambientVioletPaint);
        canvas.restore();

        canvas.save();
        canvas.translate(575f - driftB * 74f, 175f - driftA * 26f);
        canvas.drawCircle(0f, 0f, 260f, ambientCyanPaint);
        canvas.restore();

        canvas.save();
        canvas.translate(455f + driftC * 60f, 36f + driftA * 22f);
        canvas.drawCircle(0f, 0f, 200f, ambientPinkPaint);
        canvas.restore();

        canvas.save();
        canvas.clipPath(cardClipPath);
        canvas.drawRect(cardRect, cardFillPaint);

        canvas.save();
        canvas.translate(128f + driftA * 72f, 40f + driftB * 34f);
        canvas.drawCircle(0f, 0f, 250f, violetOrbPaint);
        canvas.restore();

        canvas.save();
        canvas.translate(570f - driftB * 72f, 190f - driftA * 32f);
        canvas.drawCircle(0f, 0f, 260f, cyanOrbPaint);
        canvas.restore();

        canvas.save();
        canvas.translate(458f + driftC * 54f, 24f + driftA * 28f);
        canvas.drawCircle(0f, 0f, 190f, pinkOrbPaint);
        canvas.restore();

        canvas.drawRect(cardRect, glassOverlayPaint);
        canvas.drawLine(52f, 2.5f, CARD_W - 52f, 2.5f, topSheenPaint);

        float sT = (elapsedSec % 4.5f) / 4.5f;
        if (sT > 0.36f) {
            float prog = (sT - 0.36f) / 0.64f;
            canvas.save();
            canvas.translate(prog * 1160f, 0f);
            canvas.drawPath(shimmerPath, shimmerPaint);
            canvas.restore();
        }
        canvas.restore();

        canvas.drawRoundRect(cardRect, CARD_RX, CARD_RX, cardBorderPaint);

        float rT = (elapsedSec % 2.4f) / 2.4f;
        float rEase = 1f - (1f - rT) * (1f - rT);
        float rippleR = PLAY_R * (1f + 0.45f * rEase);
        int rippleAlpha = (int) (185 * (1f - rEase));
        ripplePaint.setAlpha(Math.max(0, rippleAlpha));
        canvas.drawCircle(PLAY_CX, PLAY_CY, rippleR, ripplePaint);

        float btnScale = 1f + 0.024f * (float) Math.sin(elapsedSec * 1.55f);
        canvas.save();
        canvas.translate(PLAY_CX, PLAY_CY);
        canvas.scale(btnScale, btnScale);
        canvas.translate(-PLAY_CX, -PLAY_CY);

        canvas.drawCircle(PLAY_CX, PLAY_CY + 6f, PLAY_R * 1.06f, playShadowPaint);
        canvas.drawCircle(PLAY_CX, PLAY_CY, PLAY_R, playBodyPaint);

        canvas.save();
        canvas.clipPath(playClipPath);
        canvas.drawOval(glossDomeRect, playGlossPaint);
        canvas.drawOval(bounceGlowRect, playBouncePaint);
        canvas.restore();

        canvas.drawCircle(PLAY_CX, PLAY_CY, PLAY_R, playRimPaint);

        canvas.save();
        canvas.translate(0f, 4f);
        canvas.drawPath(playPath, playTriShadowPaint);
        canvas.restore();
        canvas.drawPath(playPath, playTriPaint);
        canvas.restore();

        canvas.drawText("FREE", 236f, 83f, freeTextPaint);
        canvas.drawText("MOVIES", 230f, 168f, moviesTextPaint);

        canvas.restore();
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
