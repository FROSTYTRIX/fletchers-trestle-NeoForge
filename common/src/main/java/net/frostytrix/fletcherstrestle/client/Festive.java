package net.frostytrix.fletcherstrestle.client;

import java.util.Calendar;

/**
 * Christmas as vanilla's chests count it: 24 to 26 December on this computer's
 * clock. Bolt Wardens dress up as nutcrackers then.
 *
 * <p>Like the chests, it is looked at when renderers are built (at start-up and
 * on every resource reload), so wardens and chests change together. The system
 * property {@code fletcherstrestle.christmas} turns it on whatever the date.</p>
 */
public final class Festive {
    private static boolean christmas = check();

    private Festive() {
    }

    public static boolean christmas() {
        return christmas;
    }

    /** Looks at the date again. Called when the warden's renderer is built. */
    public static void refresh() {
        christmas = check();
    }

    private static boolean check() {
        if (Boolean.getBoolean("fletcherstrestle.christmas")) return true;
        Calendar calendar = Calendar.getInstance();
        int day = calendar.get(Calendar.DATE);
        return calendar.get(Calendar.MONTH) == Calendar.DECEMBER && day >= 24 && day <= 26;
    }
}
