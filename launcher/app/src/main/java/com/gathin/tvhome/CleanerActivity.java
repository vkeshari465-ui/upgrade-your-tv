package com.gathin.tvhome;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Closes background apps and shows the memory that is really free, before and after. From Android 14 an app can
 * only close itself, so there it says so and offers the system's app list.
 */
public final class CleanerActivity extends Activity {
    private TextView status;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_cleaner);
        status = findViewById(R.id.cleanerStatus);
        status.setText("Free RAM: " + freeMb() + " MB");
        findViewById(R.id.cleanerRocket).setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                status.setText("Android 14+ does not let apps close other apps. Use Manage apps below.");
                return;
            }
            long before = freeMb();
            close();
            v.animate().translationY(-60).setDuration(350)
                    .withEndAction(() -> v.animate().translationY(0).setDuration(350));
            status.postDelayed(() -> status.setText("Free RAM: " + before + " MB → " + freeMb() + " MB"), 900);
        });
        Button manage = findViewById(R.id.cleanerManage);
        manage.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
            } catch (ActivityNotFoundException | SecurityException e) {
                Toast.makeText(this, R.string.not_available, Toast.LENGTH_LONG).show();
            }
        });
        findViewById(R.id.cleanerRocket).requestFocus();
    }

    private void close() {
        ActivityManager am = getSystemService(ActivityManager.class);
        for (String category : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(category);
            for (ResolveInfo r : getPackageManager().queryIntentActivities(main, 0)) {
                String pkg = r.activityInfo.packageName;
                if (!pkg.equals(getPackageName())) am.killBackgroundProcesses(pkg);
            }
        }
    }

    private long freeMb() {
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        getSystemService(ActivityManager.class).getMemoryInfo(info);
        return info.availMem / (1024 * 1024);
    }
}
