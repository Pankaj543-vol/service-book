package in.pankaj.camguard;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.HashMap;

/** Android calls this for each new notification. Anything that is not from the Tapo app is ignored at once. */
public class Listener extends NotificationListenerService {
    private final long[] last = new long[3];
    private final HashMap<String, String> seen = new HashMap<String, String>();

    @Override public void onNotificationPosted(StatusBarNotification n) {
        if (n == null || !Rules.isTapo(n.getPackageName())) return;
        Notification x = n.getNotification();
        if ((x.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        Bundle e = x.extras;
        CharSequence body = e.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if (body == null) body = e.getCharSequence(Notification.EXTRA_TEXT);
        String text = e.getCharSequence(Notification.EXTRA_TITLE, "") + ": " + (body == null ? "" : body);
        if (text.equals(seen.get(n.getKey()))) return;      // same notification refreshed, not a new event
        if (seen.size() > 200) seen.clear();
        seen.put(n.getKey(), text);

        int kind = Rules.kind(text, Store.words(this, "tamperWords", Rules.TAMPER_WORDS),
                Store.words(this, "personWords", Rules.PERSON_WORDS));
        String name = kind == Rules.TAMPER ? "[TAMPER] " : kind == Rules.PERSON ? "[PERSON] " : "[silent] ";
        Store.log(this, name + text);
        if (kind == Rules.NONE || !Store.on(this, "guard")) return;
        if (!Store.on(this, kind == Rules.TAMPER ? "tamperOn" : "personOn")) return;
        long now = System.currentTimeMillis();
        if (now - last[kind] < Store.num(this, "gap", 20) * 1000L) return;
        last[kind] = now;
        Alarm.fire(this, kind, x.contentIntent);
    }
}
