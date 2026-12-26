package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;

/** Asks for the viewer's name. It is saved until changed in Launcher settings. */
final class NameDialog {
    private NameDialog() {}

    static void show(Activity activity, Runnable saved) {
        EditText input = new EditText(activity);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
        input.setText(Welcome.name(activity));
        new AlertDialog.Builder(activity)
                .setTitle(R.string.upgrade_name_title)
                .setView(input)
                .setPositiveButton(android.R.string.ok, (d, which) -> {
                    Welcome.prefs(activity).edit()
                            .putString(Welcome.NAME, input.getText().toString().trim()).apply();
                    Welcome.greet(activity);
                    saved.run();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
