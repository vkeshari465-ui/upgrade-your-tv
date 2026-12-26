package com.vkeshari.upgradetv;

import android.app.Activity;
import android.content.res.AssetFileDescriptor;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.InputStream;

/** Installs the TV launcher bundled in this app onto an Android TV over Wi-Fi. */
public final class TvActivity extends Activity {
    private static final String HOME = "com.gathin.tvhome/.MainActivity";
    private EditText address;
    private TextView status;
    private volatile boolean busy;

    private interface Job {
        String run(Adb adb) throws Exception;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 24);
        column.setPadding(pad, pad * 2, pad, pad);
        column.addView(Ui.text(this, "TV setup", 30));
        column.addView(Ui.text(this, "1. Phone and TV on the same Wi-Fi. VPN off.\n"
                + "2. On the TV turn on Developer options > USB / Network debugging.\n"
                + "3. Type the TV's IP address (TV Settings > Network).", 16));
        address = new EditText(this);
        address.setHint("192.168.1.15");
        address.setInputType(InputType.TYPE_CLASS_TEXT);
        address.setTextColor(0xFFFFFFFF);
        address.setHintTextColor(0x88FFFFFF);
        address.setText(getSharedPreferences("home", MODE_PRIVATE).getString("tv", ""));
        column.addView(address);
        column.addView(Ui.button(this, "Install on TV", () -> connect(this::install)));
        column.addView(Ui.button(this, "Make it the TV's Home", () -> connect(
                adb -> "TV says: " + adb.run("shell:cmd package set-home-activity " + HOME, null, 0))));
        column.addView(Ui.button(this, "Remove from TV", () -> connect(
                adb -> "TV says: " + adb.run("shell:pm uninstall com.gathin.tvhome", null, 0))));
        status = Ui.text(this, "", 16);
        column.addView(status);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(Ui.night());
        scroll.addView(column);
        setContentView(scroll);
    }

    private String install(Adb adb) throws Exception {
        String result;
        try (AssetFileDescriptor size = getAssets().openFd("tv.apk");
             InputStream apk = getAssets().open("tv.apk")) {
            result = adb.run("exec:cmd package install -r -S " + size.getLength(), apk, size.getLength());
        }
        if (!result.contains("Success")) {
            return "Install failed: " + result
                    + "\nIf it mentions UPDATE_INCOMPATIBLE, press Remove from TV first.";
        }
        adb.run("shell:am start -n " + HOME, null, 0);
        return "Installed. Look at the TV.";
    }

    private void connect(Job job) {
        String host = address.getText().toString().trim();
        if (busy || host.isEmpty()) return;
        busy = true;
        getSharedPreferences("home", MODE_PRIVATE).edit().putString("tv", host).apply();
        status.setText("Connecting... if the TV asks to allow debugging, choose Allow.");
        new Thread(() -> {
            String message;
            try (Adb adb = Adb.connect(getApplicationContext(), host)) {
                message = job.run(adb);
            } catch (Exception e) {
                message = "Could not connect: " + e.getMessage();
            }
            String shown = message;
            busy = false;
            runOnUiThread(() -> status.setText(shown));
        }).start();
    }
}
