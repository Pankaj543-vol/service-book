package in.pankaj.camguard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class StopReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { Alarm.stop(c.getApplicationContext()); }
}
