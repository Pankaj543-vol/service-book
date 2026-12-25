package in.pankaj.camguard;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class Main extends Activity {
    private LinearLayout box;
    private TextView state, log;
    private Button allow;
    private EditText siren, gap, tamperWords, personWords;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        final ScrollView s = new ScrollView(this);
        s.setBackgroundColor(Color.WHITE);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        final int m = dp(16);
        box.setPadding(m, m, m, m);
        s.addView(box);
        s.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
                box.setPadding(m, m + i.getSystemWindowInsetTop(), m, m + i.getSystemWindowInsetBottom());
                return i;
            }
        });
        setContentView(s);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        getWindow().setStatusBarColor(Color.WHITE);

        text("CamGuard", 24, Color.BLACK);
        state = text("", 18, Color.WHITE);
        state.setPadding(m, m, m, m);
        allow = button("অনুমতি দিন", new View.OnClickListener() { public void onClick(View v) {
            open(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        }});
        button("অনুমতি না হলে: App info খুলুন", new View.OnClickListener() { public void onClick(View v) {
            open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        }});

        toggle("পাহারা চালু", "guard");
        toggle("ক্যামেরায় হাত পড়লে সাইরেন", "tamperOn");
        toggle("মানুষ দেখলে মুখে বলবে", "personOn");

        text("পরীক্ষা", 18, Color.BLACK);
        button("সাইরেন বাজিয়ে দেখুন", new View.OnClickListener() { public void onClick(View v) { Alarm.fire(Main.this, Rules.TAMPER, null); }});
        button("মানুষের আওয়াজ শুনুন", new View.OnClickListener() { public void onClick(View v) { Alarm.fire(Main.this, Rules.PERSON, null); }});
        button("আওয়াজ থামান", new View.OnClickListener() { public void onClick(View v) { Alarm.stop(getApplicationContext()); }});

        text("শেষ খবর", 18, Color.BLACK);
        log = text("", 14, Color.DKGRAY);

        text("সেটিংস", 18, Color.BLACK);
        siren = field("সাইরেন কত সেকেন্ড বাজবে", Store.p(this).getString("siren", "30"), true);
        gap = field("পরপর দুই আওয়াজের মাঝে কত সেকেন্ড", Store.p(this).getString("gap", "20"), true);
        tamperWords = field("Tamper words", Store.words(this, "tamperWords", Rules.TAMPER_WORDS), false);
        personWords = field("Person words", Store.words(this, "personWords", Rules.PERSON_WORDS), false);
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override protected void onPause() {
        Store.p(this).edit().putString("siren", siren.getText().toString()).putString("gap", gap.getText().toString())
             .putString("tamperWords", tamperWords.getText().toString())
             .putString("personWords", personWords.getText().toString()).apply();
        super.onPause();
    }

    private void refresh() {
        String on = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        String me = new ComponentName(this, Listener.class).flattenToString();
        boolean ok = on != null && on.contains(me);
        boolean guard = Store.on(this, "guard");
        state.setText(!ok ? "অনুমতি দেওয়া হয়নি, পাহারা চলছে না" : guard ? "পাহারা চলছে" : "পাহারা বন্ধ আছে");
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(dp(10));
        d.setColor(ok && guard ? 0xFF2E7D32 : 0xFFC62828);
        state.setBackground(d);
        allow.setVisibility(ok ? View.GONE : View.VISIBLE);
        String l = Store.p(this).getString("log", "");
        log.setText(l.length() == 0 ? "এখনও কিছু আসেনি" : l);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void open(Intent i) {
        try { startActivity(i); } catch (RuntimeException e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }

    private void add(View v) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(10);
        box.addView(v, p);
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        add(t);
        return t;
    }

    private Button button(String s, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setOnClickListener(l);
        add(b);
        return b;
    }

    private void toggle(String s, final String key) {
        Switch w = new Switch(this);
        w.setText(s);
        w.setTextSize(18);
        w.setTextColor(Color.BLACK);
        w.setMinHeight(dp(48));
        w.setChecked(Store.on(this, key));
        w.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton v, boolean on) {
                Store.p(Main.this).edit().putBoolean(key, on).apply();
                refresh();
            }
        });
        add(w);
    }

    private EditText field(String label, String value, boolean number) {
        text(label, 14, Color.DKGRAY);
        EditText e = new EditText(this);
        e.setText(value);
        e.setTextColor(Color.BLACK);
        e.setInputType(number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        add(e);
        return e;
    }
}
