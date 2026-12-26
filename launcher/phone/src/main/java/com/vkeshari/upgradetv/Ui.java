package com.vkeshari.upgradetv;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.TextView;

final class Ui {
    private Ui() {}

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context c, String s, int sp) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(0xFFFFFFFF);
        t.setPadding(0, dp(c, 6), 0, dp(c, 6));
        return t;
    }

    static Button button(Context c, String s, Runnable action) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(0xFFFFFFFF);
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFF7C4DFF, 0xFFFF2D95});
        shape.setCornerRadius(dp(c, 28));
        b.setBackground(shape);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    static GradientDrawable night() {
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF2A0A4A, 0xFF02040F});
    }
}
