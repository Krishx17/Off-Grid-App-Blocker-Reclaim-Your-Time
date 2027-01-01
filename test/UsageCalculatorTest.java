import com.example.apptimer.UsageCalculator;
import static com.example.apptimer.UsageCalculator.*;

public class UsageCalculatorTest {
    static void eq(long want, long got) {
        if (want != got) throw new AssertionError("want " + want + " got " + got);
    }

    public static void main(String[] args) {
        UsageCalculator c = new UsageCalculator(1000);
        // Session crossing midnight counts only the part after it.
        c.add(RESUMED, "a", "x", 500);
        c.add(PAUSED, "a", "x", 1500);
        eq(500, c.used("a", 9000));
        // Switching screens inside one app does not double count.
        c.add(RESUMED, "a", "x", 2000);
        c.add(RESUMED, "a", "y", 2100);
        c.add(PAUSED, "a", "x", 2200);
        c.add(STOPPED, "a", "x", 2300);
        eq(1500, c.used("a", 3000));
        // Screen off stops the clock.
        c.add(SCREEN_OFF, "android", null, 3000);
        eq(1500, c.used("a", 9000));
        eq(0, c.onScreen().size());
        // A running session counts up to now.
        c.add(RESUMED, "b", "z", 4000);
        eq(700, c.used("b", 4700));
        eq(1, c.onScreen().size());
        // Reopening a screen: the old copy's STOPPED arrives after the new copy's RESUMED.
        c.add(RESUMED, "c", "main", 5000);
        c.add(PAUSED, "c", "main", 5100);
        c.add(RESUMED, "c", "main", 5200);
        c.add(STOPPED, "c", "main", 5300);
        eq(1, c.onScreen().contains("c") ? 1 : 0);
        eq(900, c.used("c", 6000));
        System.out.println("All tests passed");
    }
}
