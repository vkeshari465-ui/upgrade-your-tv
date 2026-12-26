package com.gathin.tvhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/** A small offline assistant: opens apps, tells the time and date, and reaches the cleaner and settings. */
public final class AssistantActivity extends Activity {
    private static final int SPEECH = 1;
    private TextView reply;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_assistant);
        reply = findViewById(R.id.assistantReply);
        EditText input = findViewById(R.id.assistantInput);
        input.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_GO && event == null) return false;
            answer(v.getText().toString());
            v.setText("");
            return true;
        });
        findViewById(R.id.assistantMic).setOnClickListener(v -> {
            try {
                startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM),
                        SPEECH);
            } catch (ActivityNotFoundException e) {
                say("Voice input is not available on this TV. Please type.");
            }
        });
        String name = Welcome.name(this);
        say("Hi " + (name.isEmpty() ? "there" : name) + "! Try: open youtube, time, date, clean, settings.");
        findViewById(R.id.assistantMic).requestFocus();
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != SPEECH || result != RESULT_OK || data == null) return;
        ArrayList<String> heard = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (heard != null && !heard.isEmpty()) answer(heard.get(0));
    }

    private void answer(String question) {
        String q = question.toLowerCase(Locale.ROOT).trim();
        if (q.isEmpty()) return;
        if (q.startsWith("open ")) {
            open(q.substring(5).trim());
        } else if (q.contains("time")) {
            say("It is " + DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date()));
        } else if (q.contains("date")) {
            say("Today is " + DateFormat.getDateInstance(DateFormat.FULL).format(new Date()));
        } else if (q.contains("clean")) {
            startActivity(new Intent(this, CleanerActivity.class));
        } else if (q.contains("setting")) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        } else {
            say("I can open apps, tell the time or date, clean, or open settings.");
        }
    }

    private void open(String wanted) {
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo r : getPackageManager().queryIntentActivities(main, 0)) {
            if (!r.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT).contains(wanted)) continue;
            Intent start = getPackageManager().getLeanbackLaunchIntentForPackage(r.activityInfo.packageName);
            if (start != null) {
                startActivity(start);
                return;
            }
        }
        say("I could not find " + wanted);
    }

    private void say(String text) {
        reply.setText(text);
        Welcome.say(this, text, false);
    }

    @Override
    protected void onStop() {
        super.onStop();
        Welcome.stop();
    }
}
