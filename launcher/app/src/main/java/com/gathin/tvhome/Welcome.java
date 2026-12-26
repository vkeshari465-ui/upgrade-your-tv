package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.Locale;

/** The viewer's saved name, and the spoken welcome when the TV comes on. */
final class Welcome {
    static final String NAME = "user_name";
    static final String VOICE = "welcome_voice";
    static final String HINDI = "welcome_hindi";
    static final String ASKED = "name_asked";
    private static final String BOOT = "welcomed_boot";

    private static TextToSpeech tts;

    private Welcome() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
    }

    static String name(Context c) {
        return prefs(c).getString(NAME, "").trim();
    }

    /** Once per boot, so Home restarting in the background does not greet again. */
    static void onBoot(Context c) {
        int boot = Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, 0);
        if (name(c).isEmpty() || prefs(c).getInt(BOOT, -1) == boot) return;
        prefs(c).edit().putInt(BOOT, boot).apply();
        greet(c);
    }

    static void greet(Context c) {
        String name = name(c);
        if (name.isEmpty() || !prefs(c).getBoolean(VOICE, true)) return;
        boolean hindi = prefs(c).getBoolean(HINDI, false);
        say(c, hindi ? "स्वागत है, " + name : "Welcome, " + name, hindi);
    }

    static void say(Context c, String text, boolean hindi) {
        stop();
        Context app = c.getApplicationContext();
        final TextToSpeech[] engine = new TextToSpeech[1];
        engine[0] = new TextToSpeech(app, status -> {
            if (status != TextToSpeech.SUCCESS || tts != engine[0]) return;
            engine[0].setLanguage(new Locale(hindi ? "hi" : "en", "IN"));
            engine[0].setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) {}
                @Override public void onDone(String id) { engine[0].shutdown(); }
                @Override public void onError(String id) { engine[0].shutdown(); }
            });
            engine[0].speak(text, TextToSpeech.QUEUE_FLUSH, null, "welcome");
        });
        tts = engine[0];
    }

    static void stop() {
        if (tts != null) tts.shutdown();
        tts = null;
    }
}
