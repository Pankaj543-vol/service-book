package in.pankaj.camguard;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Vibrator;
import android.speech.tts.TextToSpeech;
import java.util.Locale;

/** Makes the noise: a siren for tampering, a spoken sentence for a person. */
class Alarm {
    static final Handler H = new Handler(Looper.getMainLooper());
    static MediaPlayer player;
    static TextToSpeech tts;
    static int savedVolume = -1;
    static final long[] BUZZ = {0, 700, 300};
    static final AudioAttributes LOUD = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();

    static void fire(final Context any, final int kind, final PendingIntent open) {
        final Context c = any.getApplicationContext();
        H.post(new Runnable() { public void run() {
            if (kind == Rules.TAMPER) tamper(c, open); else person(c, open);
        }});
    }

    private static void tamper(final Context c, PendingIntent open) {
        int sec = Store.num(c, "siren", 30);
        show(c, 2, "ক্যামেরায় হাত পড়েছে!", "চাপ দিলে Tapo অ্যাপ খুলবে", open);
        wake(c, sec);
        stop(c);
        louder(c);
        try {
            Uri u = RingtoneManager.getActualDefaultRingtoneUri(c, RingtoneManager.TYPE_ALARM);
            if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            player = new MediaPlayer();
            player.setAudioAttributes(LOUD);
            player.setDataSource(c, u);
            player.setLooping(true);
            player.prepare();
            player.start();
        } catch (Exception e) {
            player = null;
            Store.log(c, "Siren error: " + e.getMessage());
            speak(c, "সাবধান! ক্যামেরায় হাত পড়েছে!", "Warning! Camera tampering!");
        }
        Vibrator v = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null) v.vibrate(BUZZ, 0, LOUD);
        H.postDelayed(end(c), sec * 1000L);
    }

    private static Runnable ender;
    private static Runnable end(final Context c) {
        ender = new Runnable() { public void run() { stop(c); } };
        return ender;
    }

    private static void person(Context c, PendingIntent open) {
        show(c, 1, "বাড়িতে মানুষ দেখা গেছে", "চাপ দিলে Tapo অ্যাপ খুলবে", open);
        wake(c, 10);
        speak(c, "বাড়িতে মানুষ দেখা গেছে", "Person detected at home");
    }

    static void stop(Context c) {
        if (ender != null) { H.removeCallbacks(ender); ender = null; }
        if (player != null) {
            try { player.stop(); } catch (IllegalStateException e) { /* already stopped */ }
            player.release();
            player = null;
        }
        Vibrator v = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null) v.cancel();
        if (savedVolume >= 0) {
            volume(c, savedVolume);
            savedVolume = -1;
        }
    }

    private static void louder(Context c) {
        AudioManager a = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        savedVolume = a.getStreamVolume(AudioManager.STREAM_ALARM);
        volume(c, a.getStreamMaxVolume(AudioManager.STREAM_ALARM));
    }

    private static void volume(Context c, int v) {
        try { ((AudioManager) c.getSystemService(Context.AUDIO_SERVICE)).setStreamVolume(AudioManager.STREAM_ALARM, v, 0); }
        catch (SecurityException e) { /* Do Not Disturb does not allow it; play at the present volume */ }
    }

    private static void wake(Context c, int sec) {
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "camguard:alert").acquire((sec + 3) * 1000L);
    }

    private static void speak(final Context c, final String bn, final String en) {
        if (tts != null) { say(bn, en); return; }
        tts = new TextToSpeech(c, new TextToSpeech.OnInitListener() { public void onInit(int status) {
            if (status == TextToSpeech.SUCCESS) say(bn, en);
            else { tts = null; Store.log(c, "Voice not available on this phone"); }
        }});
    }

    private static void say(String bn, String en) {
        tts.setAudioAttributes(LOUD);
        Locale bengali = new Locale("bn", "IN");
        boolean ok = tts.isLanguageAvailable(bengali) >= TextToSpeech.LANG_AVAILABLE;
        tts.setLanguage(ok ? bengali : Locale.ENGLISH);
        String s = ok ? bn : en;
        tts.speak(s, TextToSpeech.QUEUE_FLUSH, null, "a");
        tts.speak(s, TextToSpeech.QUEUE_ADD, null, "b");
    }

    private static void show(Context c, int id, String title, String body, PendingIntent open) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b = new Notification.Builder(c);
        if (Build.VERSION.SDK_INT >= 26) {
            // Channels are newer than the library this is built with, so they are reached by name.
            try {
                Class<?> k = Class.forName("android.app.NotificationChannel");
                Object ch = k.getConstructor(String.class, CharSequence.class, int.class).newInstance("alerts", "Camera alerts", 4);
                k.getMethod("setSound", Uri.class, AudioAttributes.class).invoke(ch, null, null);
                NotificationManager.class.getMethod("createNotificationChannel", k).invoke(nm, ch);
                Notification.Builder.class.getMethod("setChannelId", String.class).invoke(b, "alerts");
            } catch (Exception e) { Store.log(c, "Channel error: " + e); }
        }
        PendingIntent stop = PendingIntent.getBroadcast(c, 0, new Intent(c, StopReceiver.class), 0x04000000);
        if (open == null) open = tapo(c);
        b.setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle(title).setContentText(body)
         .setPriority(Notification.PRIORITY_MAX).setCategory(Notification.CATEGORY_ALARM).setAutoCancel(true)
         .setDeleteIntent(stop).setContentIntent(open)
         .addAction(new Notification.Action.Builder(null, "আওয়াজ থামান", stop).build());
        try { nm.notify(id, b.build()); } catch (RuntimeException e) { Store.log(c, "Notification error: " + e); }
    }

    static PendingIntent tapo(Context c) {
        Intent i = c.getPackageManager().getLaunchIntentForPackage("com.tplink.iot");
        if (i == null) i = new Intent(c, Main.class);
        return PendingIntent.getActivity(c, 1, i, 0x04000000);
    }
}
