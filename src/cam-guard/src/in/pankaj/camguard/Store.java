package in.pankaj.camguard;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Settings and the list of recent alerts. Everything stays on this phone. */
class Store {
    static SharedPreferences p(Context c) { return c.getSharedPreferences("camguard", Context.MODE_PRIVATE); }
    static boolean on(Context c, String key) { return p(c).getBoolean(key, true); }
    static int num(Context c, String key, int d) {
        try { return Math.max(1, Integer.parseInt(p(c).getString(key, "" + d).trim())); }
        catch (NumberFormatException e) { return d; }
    }
    static String words(Context c, String key, String d) {
        String s = p(c).getString(key, d);
        return s.trim().length() == 0 ? d : s;
    }
    static void log(Context c, String line) {
        String when = new SimpleDateFormat("dd-MM hh:mm:ss a", Locale.ENGLISH).format(new Date());
        String[] old = p(c).getString("log", "").split("\n");
        StringBuilder b = new StringBuilder(when + "  " + line.replace('\n', ' '));
        for (int i = 0; i < old.length && i < 29; i++) if (old[i].length() > 0) b.append('\n').append(old[i]);
        p(c).edit().putString("log", b.toString()).apply();
    }
}
