package com.example.apptimer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Turns a time-ordered stream of usage events into time on screen per app. Plain Java, so testable. */
public class UsageCalculator {
    // Same values as the android.app.usage.UsageEvents.Event constants.
    public static final int RESUMED = 1;
    public static final int PAUSED = 2;
    public static final int SCREEN_OFF = 16;
    public static final int STOPPED = 23; // Ignored: it can arrive after a newer copy resumed.
    public static final int SHUTDOWN = 26;

    private final long dayStart;
    private final Map<String, Set<String>> open = new HashMap<String, Set<String>>();
    private final Map<String, Long> since = new HashMap<String, Long>();
    private final Map<String, Long> total = new HashMap<String, Long>();

    public UsageCalculator(long dayStart) {
        this.dayStart = dayStart;
    }

    public void add(int type, String pkg, String activity, long time) {
        if (type == SCREEN_OFF || type == SHUTDOWN) {
            for (String p : since.keySet()) credit(p, time);
            since.clear();
            open.clear();
        } else if (type == RESUMED) {
            Set<String> set = open.get(pkg);
            if (set == null) open.put(pkg, set = new HashSet<String>());
            if (set.isEmpty()) since.put(pkg, time);
            set.add(activity);
        } else if (type == PAUSED) {
            Set<String> set = open.get(pkg);
            if (set != null && set.remove(activity) && set.isEmpty()) {
                credit(pkg, time);
                since.remove(pkg);
            }
        }
    }

    private void credit(String pkg, long end) {
        long length = end - Math.max(since.get(pkg), dayStart);
        if (length > 0) total.put(pkg, get(total, pkg) + length);
    }

    private static long get(Map<String, Long> map, String key) {
        Long value = map.get(key);
        return value == null ? 0 : value;
    }

    /** Milliseconds used since dayStart, including a session still running at 'now'. */
    public long used(String pkg, long now) {
        long result = get(total, pkg);
        if (since.containsKey(pkg)) result += Math.max(0, now - Math.max(since.get(pkg), dayStart));
        return result;
    }

    /** Apps on screen right now (more than one in split screen). */
    public Set<String> onScreen() {
        return new HashSet<String>(since.keySet());
    }
}
