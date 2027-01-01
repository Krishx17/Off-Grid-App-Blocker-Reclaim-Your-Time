package com.example.apptimer;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(32, 32, 32, 32);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        setContentView(scroll);
    }

    /** Redraws on every return, so permission status and minutes stay fresh. */
    @Override
    protected void onResume() {
        super.onResume();
        list.removeAllViews();

        boolean usage = Usage.hasAccess(this);
        permissionButton("1. Usage access", usage, Settings.ACTION_USAGE_ACCESS_SETTINGS);
        permissionButton("2. Accessibility (blocker)", blockerEnabled(),
                Settings.ACTION_ACCESSIBILITY_SETTINGS);

        TextView status = new TextView(this);
        status.setText(status());
        list.addView(status);

        TextView heading = new TextView(this);
        heading.setText("\nPick apps to limit to 1 hour a day each:");
        heading.setTextSize(18);
        list.addView(heading);

        final Set<String> selected = Usage.selected(this);
        UsageCalculator today = usage ? Usage.today(this) : null;
        long now = System.currentTimeMillis();

        for (ResolveInfo app : apps()) {
            final String pkg = app.activityInfo.packageName;
            long used = today == null ? 0 : today.used(pkg, now);
            final boolean spent = used >= Usage.LIMIT_MS;

            final CheckBox box = new CheckBox(this);
            box.setText(app.loadLabel(getPackageManager())
                    + (selected.contains(pkg) ? "  (" + used / 60000 + " / 60 min)" : ""));
            box.setChecked(selected.contains(pkg));
            box.setPadding(16, 24, 16, 24);
            box.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!box.isChecked() && spent) {
                        box.setChecked(true);
                        Toast.makeText(MainActivity.this,
                                "Limit reached. You can remove it tomorrow.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (box.isChecked()) selected.add(pkg);
                    else selected.remove(pkg);
                    Usage.setSelected(MainActivity.this, selected);
                }
            });
            list.addView(box);
        }
    }

    /** What the blocker last did, to tell apart "not running" from "not seeing the app". */
    private String status() {
        android.content.SharedPreferences status = getSharedPreferences("status", MODE_PRIVATE);
        long ran = status.getLong("ran", 0);
        String text = ran == 0 ? "Blocker has never run. Turn Accessibility off and on."
                : "Blocker last ran " + (System.currentTimeMillis() - ran) / 1000 + " s ago.";
        String app = status.getString("app", null);
        if (app != null) {
            text += "\nLast limited app seen: " + app + ", " + status.getLong("minutes", 0)
                    + " min, at " + android.text.format.DateFormat.getTimeFormat(this)
                    .format(new java.util.Date(status.getLong("seen", 0)));
        }
        return text;
    }

    private void permissionButton(String label, boolean granted, final String action) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label + (granted ? ": ON" : ": OFF (tap to enable)"));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(action));
            }
        });
        list.addView(button);
    }

    private boolean blockerEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return enabled != null && enabled.contains(getPackageName() + "/");
    }

    /** Launchable apps, minus this one, Settings and home screens (blocking those traps you). */
    private List<ResolveInfo> apps() {
        Set<String> skip = new HashSet<String>();
        skip.add(getPackageName());
        skip.add("com.android.settings");
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo info : getPackageManager().queryIntentActivities(home, 0)) {
            skip.add(info.activityInfo.packageName);
        }

        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> result = new ArrayList<ResolveInfo>();
        for (ResolveInfo info : getPackageManager().queryIntentActivities(launcher, 0)) {
            if (skip.add(info.activityInfo.packageName)) result.add(info);
        }
        Collections.sort(result, new Comparator<ResolveInfo>() {
            @Override
            public int compare(ResolveInfo a, ResolveInfo b) {
                return a.loadLabel(getPackageManager()).toString().compareToIgnoreCase(
                        b.loadLabel(getPackageManager()).toString());
            }
        });
        return result;
    }
}
