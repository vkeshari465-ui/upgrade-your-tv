package com.vkeshari.upgradetv;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The phone's home screen: a welcome by name, the apps, a cleaner, a small assistant and the TV setup. */
public final class HomeActivity extends Activity {
    private final List<ResolveInfo> apps = new ArrayList<>();
    private TextView greeting;
    private TextToSpeech voice;
    private boolean voiceReady;
    private String pending;

    private final BroadcastReceiver unlocked = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            welcome();
        }
    };

    private SharedPreferences prefs() {
        return getSharedPreferences("home", MODE_PRIVATE);
    }

    private String name() {
        return prefs().getString("name", "");
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        root.setBackground(Ui.night());
        root.addView(new AuroraView(this));
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setFitsSystemWindows(true);
        int pad = Ui.dp(this, 20);
        column.setPadding(pad, pad, pad, 0);
        greeting = Ui.text(this, "", 28);
        greeting.setShadowLayer(18, 0, 0, 0xFF5CF2FF);
        greeting.setOnClickListener(v -> askName());
        column.addView(greeting);
        TextClock clock = new TextClock(this);
        clock.setTextSize(54);
        clock.setTextColor(0xFFFFFFFF);
        column.addView(clock);

        LinearLayout tools = new LinearLayout(this);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        int round = Ui.dp(this, 68);
        BuddyView buddy = new BuddyView(this, null);
        buddy.setContentDescription("Assistant");
        buddy.setOnClickListener(v -> assistant());
        RocketView rocket = new RocketView(this, null);
        rocket.setContentDescription("App cleaner");
        rocket.setOnClickListener(v -> clean(v));
        tools.addView(buddy, round, round);
        tools.addView(rocket, round, round);
        View tv = Ui.button(this, "📺 TV setup", () -> startActivity(new Intent(this, TvActivity.class)));
        LinearLayout.LayoutParams wide = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        wide.leftMargin = Ui.dp(this, 16);
        tools.addView(tv, wide);
        column.addView(tools);

        GridView grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setVerticalSpacing(Ui.dp(this, 16));
        grid.setPadding(0, pad, 0, pad);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, position, id) -> open(apps.get(position)));
        column.addView(grid, ViewGroup.LayoutParams.MATCH_PARENT, 0);
        ((LinearLayout.LayoutParams) grid.getLayoutParams()).weight = 1;
        root.addView(column);
        setContentView(root);

        voice = new TextToSpeech(getApplicationContext(), status -> {
            voiceReady = status == TextToSpeech.SUCCESS;
            if (voiceReady) voice.setLanguage(new Locale("en", "IN"));
            if (voiceReady && pending != null) say(pending);
        });
        IntentFilter filter = new IntentFilter(Intent.ACTION_USER_PRESENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(unlocked, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(unlocked, filter);
        }
        if (name().isEmpty()) askName();
        else welcome();
    }

    @Override
    protected void onResume() {
        super.onResume();
        apps.clear();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : getPackageManager().queryIntentActivities(main, 0)) {
            if (!r.activityInfo.packageName.equals(getPackageName())) apps.add(r);
        }
        apps.sort((a, b) -> label(a).compareToIgnoreCase(label(b)));
        adapter.notifyDataSetChanged();
        greeting.setText(name().isEmpty() ? "Tap to set your name" : "Welcome, " + name());
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(unlocked);
        voice.shutdown();
        super.onDestroy();
    }

    private void askName() {
        EditText input = new EditText(this);
        input.setSingleLine();
        input.setText(name());
        new AlertDialog.Builder(this).setTitle("Your name").setView(input)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    prefs().edit().putString("name", input.getText().toString().trim()).apply();
                    greeting.setText("Welcome, " + name());
                    welcome();
                })
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void welcome() {
        if (!name().isEmpty()) say("Welcome, " + name());
    }

    private void say(String text) {
        if (!voiceReady) {
            pending = text;
            return;
        }
        pending = null;
        voice.speak(text, TextToSpeech.QUEUE_FLUSH, null, "home");
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    private String label(ResolveInfo r) {
        return r.loadLabel(getPackageManager()).toString();
    }

    private void open(ResolveInfo r) {
        Intent start = getPackageManager().getLaunchIntentForPackage(r.activityInfo.packageName);
        if (start != null) startActivity(start);
    }

    private long freeMb() {
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        getSystemService(ActivityManager.class).getMemoryInfo(info);
        return info.availMem / (1024 * 1024);
    }

    private void clean(View rocket) {
        rocket.animate().translationY(-60).setDuration(300)
                .withEndAction(() -> rocket.animate().translationY(0).setDuration(300));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            toast("Free RAM " + freeMb() + " MB. Android 14+ does not let an app close other apps.");
            return;
        }
        long before = freeMb();
        ActivityManager am = getSystemService(ActivityManager.class);
        for (ResolveInfo r : apps) am.killBackgroundProcesses(r.activityInfo.packageName);
        rocket.postDelayed(() -> toast("Free RAM: " + before + " MB to " + freeMb() + " MB"), 900);
    }

    private void assistant() {
        EditText input = new EditText(this);
        input.setHint("open youtube");
        new AlertDialog.Builder(this).setTitle("How can I help, " + name() + "?").setView(input)
                .setPositiveButton("Go", (d, w) -> answer(input.getText().toString()))
                .setNeutralButton("🎤 Speak", (d, w) -> {
                    try {
                        startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM), 1);
                    } catch (ActivityNotFoundException e) {
                        toast("Voice input is not available");
                    }
                }).show();
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != 1 || result != RESULT_OK || data == null) return;
        ArrayList<String> heard = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (heard != null && !heard.isEmpty()) answer(heard.get(0));
    }

    private void answer(String question) {
        String q = question.toLowerCase(Locale.ROOT).trim();
        if (q.startsWith("open ")) {
            for (ResolveInfo r : apps) {
                if (label(r).toLowerCase(Locale.ROOT).contains(q.substring(5).trim())) {
                    open(r);
                    return;
                }
            }
        } else if (q.contains("time")) {
            reply("It is " + java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                    .format(new java.util.Date()));
            return;
        } else if (q.contains("setting")) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
            return;
        }
        reply("Try: open youtube, time, or settings.");
    }

    private void reply(String text) {
        toast(text);
        say(text);
    }

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override public int getCount() { return apps.size(); }
        @Override public Object getItem(int i) { return apps.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View old, ViewGroup parent) {
            Context c = HomeActivity.this;
            LinearLayout cell = new LinearLayout(c);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            ImageView icon = new ImageView(c);
            icon.setImageDrawable(apps.get(i).loadIcon(getPackageManager()));
            cell.addView(icon, Ui.dp(c, 56), Ui.dp(c, 56));
            TextView label = Ui.text(c, label(apps.get(i)), 12);
            label.setSingleLine();
            label.setGravity(Gravity.CENTER);
            cell.addView(label);
            return cell;
        }
    };
}
