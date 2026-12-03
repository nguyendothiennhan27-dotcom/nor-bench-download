package com.norbench.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;

/** Hình minh họa màn hình chào: đồng hồ đo với kim quét và bốn nhãn CPU GPU MEM UX trôi nhẹ. */
public class SplashArt extends View {

    private static final String[] LABELS = {"CPU", "GPU", "MEM", "UX"};
    // vị trí nhãn so với tâm, tính theo bán kính đồng hồ
    private static final float[] DX = {-1.38f, 1.38f, -1.38f, 1.38f};
    private static final float[] DY = {-0.92f, -0.62f, 0.55f, 0.85f};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float needle = 0f;
    private float sway = 0f;
    private float bob = 0f;
    private ValueAnimator aNeedle;
    private ValueAnimator aSway;
    private ValueAnimator aBob;

    public SplashArt(Context c) {
        super(c);
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();

        aNeedle = ValueAnimator.ofFloat(0f, 0.74f);
        aNeedle.setDuration(1100);
        aNeedle.setStartDelay(250);
        aNeedle.setInterpolator(new OvershootInterpolator(1.3f));
        aNeedle.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                needle = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        aNeedle.start();

        aSway = ValueAnimator.ofFloat(-0.018f, 0.018f);
        aSway.setDuration(1500);
        aSway.setRepeatMode(ValueAnimator.REVERSE);
        aSway.setRepeatCount(ValueAnimator.INFINITE);
        aSway.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                sway = (Float) a.getAnimatedValue();
            }
        });
        aSway.start();

        aBob = ValueAnimator.ofFloat(0f, (float) (2 * Math.PI));
        aBob.setDuration(3600);
        aBob.setInterpolator(new LinearInterpolator());
        aBob.setRepeatCount(ValueAnimator.INFINITE);
        aBob.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                bob = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        aBob.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (aNeedle != null) aNeedle.cancel();
        if (aSway != null) aSway.cancel();
        if (aBob != null) aBob.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float h = getHeight();
        float cx = w / 2f;
        float R = Math.min(w * 0.28f, h * 0.30f);
        float cy = h * 0.50f;
        float sw = R * 0.17f;

        float frac = Math.max(0f, Math.min(1f, needle + sway));

        // nền vòng cung (rãnh)
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(sw);
        p.setColor(0xFF141C38);
        rect.set(cx - R, cy - R, cx + R, cy + R);
        c.drawArc(rect, 150f, 240f, false, p);

        // phần đã quét, gradient xanh dương sang xanh lơ như logo
        p.setShader(new LinearGradient(cx - R, 0f, cx + R, 0f, 0xFF4776E6, 0xFF38BDF8, Shader.TileMode.CLAMP));
        c.drawArc(rect, 150f, 240f * frac, false, p);
        p.setShader(null);

        // vạch chia
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeWidth(dp(2));
        p.setColor(0xFF3A4A7A);
        for (int i = 0; i <= 10; i++) {
            double a = Math.toRadians(150 + 240.0 * i / 10.0);
            float r1 = R - sw * 1.15f;
            float r2 = R - sw * 0.75f;
            c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                    cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, p);
        }

        // kim
        double na = Math.toRadians(150 + 240.0 * frac);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(sw * 0.34f);
        p.setColor(0xFFE8F1FF);
        c.drawLine(cx, cy, cx + (float) Math.cos(na) * R * 0.74f, cy + (float) Math.sin(na) * R * 0.74f, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF38A8FF);
        c.drawCircle(cx, cy, sw * 0.62f, p);
        p.setColor(0xFF060814);
        c.drawCircle(cx, cy, sw * 0.26f, p);

        // bốn nhãn trôi nhẹ, nối bằng đường đứt nét
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(sp(11));
        p.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < 4; i++) {
            float lx = cx + DX[i] * R;
            float ly = cy + DY[i] * R + (float) Math.sin(bob + i * 1.3f) * dp(4);
            float tw = p.measureText(LABELS[i]);
            float pw = tw + dp(22);
            float ph = dp(26);

            // đường nối tới vòng cung
            double ang = Math.atan2(ly - cy, lx - cx);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1));
            p.setColor(0x6638A8FF);
            p.setPathEffect(new DashPathEffect(new float[]{dp(3), dp(4)}, 0f));
            c.drawLine(lx, ly, cx + (float) Math.cos(ang) * R * 1.12f, cy + (float) Math.sin(ang) * R * 1.12f, p);
            p.setPathEffect(null);

            rect.set(lx - pw / 2f, ly - ph / 2f, lx + pw / 2f, ly + ph / 2f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF121C3F);
            c.drawRoundRect(rect, ph / 2f, ph / 2f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1.2f));
            p.setColor(0xAA38A8FF);
            c.drawRoundRect(rect, ph / 2f, ph / 2f, p);

            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFBFD9FF);
            c.drawText(LABELS[i], lx, ly + sp(4), p);
        }
    }
}
