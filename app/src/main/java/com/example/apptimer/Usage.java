package com.example.apptimer;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Process;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

final class Usage {
    /** Daily allowance for each selected app. Change this to change the limit. */
    static final long LIMIT_MS = 60 * 60 * 1000L;

    static UsageCalculator today(Context context) {
        Calendar midnight = Calendar.getInstance();
        midnight.set(Calendar.HOUR_OF_DAY, 0);
        midnight.set(Calendar.MINUTE, 0);
        midnight.set(Calendar.SECOND, 0);
        midnight.set(Calendar.MILLISECOND, 0);
        long start = midnight.getTimeInMillis();

        UsageCalculator result = new UsageCalculator(start);
        UsageStatsManager manager =
                (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
        // Look back past midnight to catch a session that was already running.
        UsageEvents events = manager.queryEvents(start - 6 * LIMIT_MS, System.currentTimeMillis());
        UsageEvents.Event event = new UsageEvents.Event();
        while (events != null && events.getNextEvent(event)) {
            result.add(event.getEventType(), event.getPackageName(), event.getClassName(),
                    event.getTimeStamp());
        }
        return result;
    }

    static boolean hasAccess(Context context) {
        AppOpsManager ops = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(),
                context.getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    static Set<String> selected(Context context) {
        return new HashSet<String>(prefs(context).getStringSet("apps", new HashSet<String>()));
    }

    static void setSelected(Context context, Set<String> apps) {
        prefs(context).edit().putStringSet("apps", new HashSet<String>(apps)).apply();
    }
}
