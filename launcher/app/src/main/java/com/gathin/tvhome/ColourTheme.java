package com.gathin.tvhome;

import android.graphics.drawable.GradientDrawable;

/** Colour themes picked on the TV: a background gradient and a greeting colour. */
enum ColourTheme {
    DEFAULT("Classic Black", 0, 0, 0),
    NEON("Neon Night", 0xFF2A0A4A, 0xFF02040F, 0xFF5CF2FF),
    OCEAN("Ocean", 0xFF063B5C, 0xFF01070D, 0xFF7FD8FF),
    SUNSET("Sunset", 0xFF5A1A2E, 0xFF0D0306, 0xFFFFB066),
    ROYAL("Royal Gold", 0xFF241A4F, 0xFF05030C, 0xFFFFD66B),
    FOREST("Forest", 0xFF0E3B27, 0xFF010805, 0xFF9BF0A8);

    static final String KEY = "colour_theme";
    final String label;
    final int top;
    final int bottom;
    final int accent;

    ColourTheme(String label, int top, int bottom, int accent) {
        this.label = label;
        this.top = top;
        this.bottom = bottom;
        this.accent = accent;
    }

    GradientDrawable background() {
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{top, bottom});
    }

    static ColourTheme of(String name) {
        for (ColourTheme t : values()) if (t.name().equals(name)) return t;
        return NEON;
    }
}
