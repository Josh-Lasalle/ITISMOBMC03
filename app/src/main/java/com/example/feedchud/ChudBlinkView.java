package com.example.feedchud;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ThreadLocalRandom;

/** Tiny closed-eye frame drawn over the existing Chud sprite at random intervals. */
public final class ChudBlinkView extends View {
    private final Paint eyePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean blinking;
    private final Runnable blink = new Runnable() {
        @Override public void run() {
            blinking = true;
            invalidate();
            handler.postDelayed(() -> { blinking = false; invalidate(); }, 105L);
            handler.postDelayed(this, ThreadLocalRandom.current().nextLong(3200L, 6300L));
        }
    };

    public ChudBlinkView(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public ChudBlinkView(Context context) { super(context); init(); }

    private void init() {
        setWillNotDraw(false);
        eyePaint.setColor(0xFF49352A);
        eyePaint.setStrokeCap(Paint.Cap.ROUND);
        eyePaint.setStrokeWidth(getResources().getDisplayMetrics().density * 2.6f);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        handler.postDelayed(blink, ThreadLocalRandom.current().nextLong(1400L, 4000L));
    }

    @Override protected void onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null);
        blinking = false;
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!blinking) return;
        float w = getWidth(), h = getHeight();
        float y = h * 0.405f;
        float eyeHalf = w * 0.035f;
        canvas.drawLine(w * 0.425f - eyeHalf, y, w * 0.425f + eyeHalf, y, eyePaint);
        canvas.drawLine(w * 0.575f - eyeHalf, y, w * 0.575f + eyeHalf, y, eyePaint);
    }
}
