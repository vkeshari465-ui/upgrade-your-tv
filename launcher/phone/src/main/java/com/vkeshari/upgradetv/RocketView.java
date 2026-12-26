package com.vkeshari.upgradetv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** A round button with a small rocket. */
public final class RocketView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public RocketView(Context context, android.util.AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float s = Math.min(getWidth(), getHeight()) / 100f;
        canvas.scale(s, s);
        fill(isFocused() ? 0xFF7C4DFF : 0xCC37306B);
        canvas.drawCircle(50, 50, 48, paint);
        canvas.rotate(45, 50, 50);
        fill(0xFFFFA726);
        triangle(canvas, 42, 68, 58, 68, 50, 88);
        fill(0xFFEF5350);
        triangle(canvas, 40, 50, 26, 72, 42, 66);
        triangle(canvas, 60, 50, 74, 72, 58, 66);
        fill(0xFFFFFFFF);
        canvas.drawOval(37, 14, 63, 72, paint);
        fill(0xFF29B6F6);
        canvas.drawCircle(50, 36, 7, paint);
    }

    private void fill(int colour) {
        paint.setColor(colour);
    }

    private void triangle(Canvas c, float ax, float ay, float bx, float by, float cx, float cy) {
        path.reset();
        path.moveTo(ax, ay);
        path.lineTo(bx, by);
        path.lineTo(cx, cy);
        path.close();
        c.drawPath(path, paint);
    }
}
