package com.geminicapture.rs118;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.Date;

public class MainActivity extends Activity {
    /** Replaced with "true" by the Xposed hook when the module is active. */
    public static boolean isModuleActive() { return false; }

    private TextView status;

    private Button button(LinearLayout l, String label, View.OnClickListener c) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(c);
        l.addView(b);
        return b;
    }

    private View.OnClickListener test(final String ch) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.save(MainActivity.this, ch,
                        "This is a test " + ch + " capture from Gemini Capture, long enough to pass filters.", "test");
                TaskerBridge.fireEvent(MainActivity.this, ch);
                refresh();
            }
        };
    }

    private View.OnClickListener open(final Class<?> cls) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, cls)); }
        };
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(pad, pad, pad, pad);

        status = new TextView(this);
        status.setTextIsSelectable(true);
        l.addView(status);

        button(l, "Settings", open(SettingsActivity.class));
        button(l, "Capture history", open(HistoryActivity.class));
        button(l, "Accessibility settings", new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
        });
        button(l, "Dump Gemini screen (5s delay, copies to clipboard)", new View.OnClickListener() {
            @Override public void onClick(View v) {
                GeminiA11yService s = GeminiA11yService.instance;
                if (s == null) Toast.makeText(MainActivity.this, "Enable the accessibility service first", Toast.LENGTH_LONG).show();
                else s.dumpIn(5000);
            }
        });
        button(l, "Send test CHAT capture", test(Store.CHAT));
        button(l, "Send test POPUP capture", test(Store.POPUP));
        button(l, "Send test PROMPT capture", test(Store.PROMPT));
        button(l, "Refresh", new View.OnClickListener() {
            @Override public void onClick(View v) { refresh(); }
        });
        ScrollView sv = new ScrollView(this);
        sv.addView(l);
        setContentView(sv);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    private String block(String title, String ch) {
        long ts = Store.ts(this, ch);
        String when = ts == 0 ? "never" : DateFormat.getDateTimeInstance().format(new Date(ts));
        return title + "\nCaptures: " + Store.count(this, ch) + "   Last: " + when
                + "\nSource: " + Store.src(this, ch) + "\nText: " + Store.text(this, ch) + "\n\n";
    }

    private boolean a11yEnabled() {
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return s != null && s.contains(getPackageName() + "/") && s.contains("GeminiA11yService");
    }

    private void refresh() {
        String hooked = Store.stats(this);
        status.setText("LSPosed module: " + (isModuleActive() ? "ACTIVE" : "not active")
                + "\nAccessibility: " + (GeminiA11yService.instance != null ? "CONNECTED"
                : (a11yEnabled() ? "enabled, not connected yet" : "off"))
                + "\n\n" + block("GEMINI APP CHAT", Store.CHAT)
                + block("POPUP ASSISTANT (Google app)", Store.POPUP)
                + block("PROMPT SENT", Store.PROMPT)
                + "Capture sources:\n"
                + (hooked.isEmpty() ? "(none reported yet)\n" : hooked));
    }
}
