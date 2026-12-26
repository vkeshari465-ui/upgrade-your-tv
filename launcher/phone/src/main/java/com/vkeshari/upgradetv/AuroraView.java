package com.vkeshari.upgradetv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/** Slowly drifting colour lights and twinkling stars behind Home. Redraws only while on screen. */
public final class AuroraView extends View {
    private static final int[] COLOURS = {0x88FF2D95, 0x8800E5FF, 0x777C4DFF};
    private final Paint[] lights = new Paint[COLOURS.length];
    private final Paint star = new Paint(Paint.ANTI_ALIAS_FLAG);

    public AuroraView(Context context) {
        super(context);
        for (int i = 0; i < lights.length; i++) {
            lights[i] = new Paint();
            lights[i].setShader(new RadialGradient(0, 0, 1, COLOURS[i], COLOURS[i] & 0x00FFFFFF,
                    Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        double t = android.os.SystemClock.uptimeMillis() / 4000.0;
        for (int i = 0; i < lights.length; i++) {
            float x = (float) (w * (0.2 + 0.3 * i + 0.15 * Math.sin(t + i * 2)));
            float y = (float) (h * (0.5 + 0.4 * Math.cos(t * 0.7 + i * 2)));
            canvas.save();
            canvas.translate(x, y);
            canvas.scale(w * 0.35f, w * 0.35f);
            canvas.drawCircle(0, 0, 1, lights[i]);
            canvas.restore();
        }
        float dot = getResources().getDisplayMetrics().density;
        for (int i = 0; i < 40; i++) {
            int alpha = (int) (110 + 100 * Math.sin(t * 4 + i));
            star.setColor((alpha << 24) | 0xFFFFFF);
            canvas.drawCircle((i * 137 % 101) / 101f * w, (i * 71 % 97) / 97f * h, dot * (1 + i % 2), star);
        }
        postInvalidateDelayed(50);
    }
}
