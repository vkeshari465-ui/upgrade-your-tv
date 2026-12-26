package com.vkeshari.upgradetv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** The assistant's little doll. */
public final class BuddyView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public BuddyView(Context context, android.util.AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float s = Math.min(getWidth(), getHeight()) / 100f;
        canvas.scale(s, s);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(isFocused() ? 0xFF00BFA5 : 0xCC14514A);
        canvas.drawCircle(50, 50, 48, paint);
        paint.setColor(0xFF4E342E);
        canvas.drawCircle(50, 42, 27, paint);
        paint.setColor(0xFFFFCC9C);
        canvas.drawCircle(50, 48, 23, paint);
        paint.setColor(0xFFFF7043);
        canvas.drawRoundRect(32, 71, 68, 92, 12, 12, paint);
        paint.setColor(0xFF212121);
        canvas.drawCircle(41, 46, 3.5f, paint);
        canvas.drawCircle(59, 46, 3.5f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3);
        canvas.drawArc(40, 48, 60, 62, 20, 140, false, paint);
    }
}
