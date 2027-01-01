package com.example.apptimer;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Set;

public class BlockerService extends AccessibilityService {
    private static final long CHECK_EVERY_MS = 2000;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            check();
            handler.postDelayed(this, CHECK_EVERY_MS);
        }
    };

    private final Runnable soon = new Runnable() {
        @Override
        public void run() {
            check();
        }
    };

    @Override
    protected void onServiceConnected() {
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // A window changed. Usage events lag slightly, so check after a short pause.
        handler.removeCallbacks(soon);
        handler.postDelayed(soon, 500);
    }

    private View cover;

    private void check() {
        SharedPreferences status = getSharedPreferences("status", MODE_PRIVATE);
        status.edit().putLong("ran", System.currentTimeMillis()).apply();
        PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
        Set<String> selected = Usage.selected(this);
        if (!power.isInteractive() || selected.isEmpty() || !Usage.hasAccess(this)) {
            uncover();
            return;
        }

        UsageCalculator today = Usage.today(this);
        long now = System.currentTimeMillis();
        for (String pkg : today.onScreen()) {
            if (!selected.contains(pkg)) continue;
            long used = today.used(pkg, now);
            status.edit().putString("app", pkg).putLong("seen", now)
                    .putLong("minutes", used / 60000).apply();
            if (used >= Usage.LIMIT_MS) {
                cover();
                return;
            }
        }
        uncover();
    }

    /**
     * Draws over the blocked app. An accessibility overlay needs no extra permission, unlike
     * opening an activity from the background, which some phones silently refuse.
     */
    private void cover() {
        if (cover != null) return;
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(Color.BLACK);

        TextView text = new TextView(this);
        text.setText("Time's up\n\nThis app has used its 1 hour for today.\nIt unlocks at midnight.");
        text.setTextSize(20);
        text.setTextColor(Color.WHITE);
        text.setGravity(Gravity.CENTER);
        layout.addView(text);

        Button button = new Button(this);
        button.setText("Go to home screen");
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performGlobalAction(GLOBAL_ACTION_HOME);
                uncover();
            }
        });
        layout.addView(button, new LinearLayout.LayoutParams(-2, -2));

        ((WindowManager) getSystemService(WINDOW_SERVICE)).addView(layout,
                new WindowManager.LayoutParams(-1, -1,
                        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                        PixelFormat.OPAQUE));
        cover = layout;
    }

    private void uncover() {
        if (cover == null) return;
        ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(cover);
        cover = null;
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        uncover();
        super.onDestroy();
    }
}
